package com.salk.aris_backend.audit.internal;

import com.salk.aris_backend.backup.api.BackupCommandService;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * AuditService verwaltet die Audit-Historie von Entitäten in der Datenbank.
 *
 * Dieser Service nutzt Hibernate Envers, um alle Änderungen an Entitäten zu verfolgen und zu speichern.
 * Er ermöglicht die Abfrage von Revisionshistorien, das Abrufen von Entitätszuständen zu bestimmten
 * Zeitpunkten sowie die Verwaltung von Revisionsinformationen mit Benutzer- und Zeitstempel-Daten.
 */
@Service
@Transactional(readOnly = true)
public class AuditService {

    @PersistenceContext
    private EntityManager entityManager;

    private final BackupCommandService backupCommandService;

    @Value("${audit.retention-days:365}")
    private int auditRetentionDays;

    public AuditService(BackupCommandService backupCommandService) {
        this.backupCommandService = backupCommandService;
    }

    /**
     * Ruft alle Entitäten ab, die in einer bestimmten Revision geändert wurden.
     *
     * @param revId Die Revisions-ID, für die alle Änderungen abgerufen werden sollen
     * @return Eine Map mit Entitätstypen als Keys und Listen der geänderten Entitäten als Values
     */
    public Map<String, List<Object>> getEverythingAtRevision(Number revId) {
        AuditReader reader = AuditReaderFactory.get(entityManager);

        // Hibernate 6: use getCrossTypeRevisionChangesReader()
        // Requires org.hibernate.envers.track_entities_changed_in_revision=true
        List<Object> allChangedEntities = reader.getCrossTypeRevisionChangesReader()
                .findEntities(revId);

        Map<String, List<Object>> changesByEntity = new HashMap<>();

        if (allChangedEntities != null) {
            for (Object entity : allChangedEntities) {
                // Strip Hibernate proxy suffixes from class name
                String entityName  = entity.getClass().getSimpleName().split("\\$")[0];
                changesByEntity.computeIfAbsent(entityName, k -> new ArrayList<>()).add(entity);
            }
        }

        return changesByEntity;
    }

    /**
     * Ruft die komplette Änderungshistorie einer bestimmten Entität ab.
     *
     * Die Ergebnisse werden nach Revisionsnummer in absteigender Reihenfolge sortiert,
     * so dass die neuesten Änderungen zuerst erscheinen.
     *
     * @param <T> Der Typ der Entität
     * @param entityClass Die Klasse der Entität, deren Historie abgerufen werden soll
     * @param id Die ID der Entität
     * @return Eine Liste von AuditHistoryDTO-Objekten mit Entität, Revisions-ID,
     *         Zeitstempel, Benutzer und Änderungstyp
     */
    @SuppressWarnings("unchecked")
    public <T> List<AuditHistoryDTO<T>> getEntityHistory(Class<T> entityClass, Object id) {
        AuditReader reader = AuditReaderFactory.get(entityManager);

        List<Object[]> results = reader.createQuery()
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.id().eq(id))
                .addOrder(AuditEntity.revisionNumber().desc())
                .getResultList();

        List<AuditHistoryDTO<T>> historyList = new ArrayList<>();
        for (Object[] row : results) {
            T entity = (T) row[0];
            CustomRevisionEntity rev = (CustomRevisionEntity) row[1];
            RevisionType type = (RevisionType) row[2];

            historyList.add(new AuditHistoryDTO<>(
                    entity,
                    rev.getId(),
                    rev.getTimestamp(),
                    rev.getModifierUser(),
                    type.name()
            ));
        }
        return historyList;
    }

    /**
     * Ruft den Zustand einer Entität zu einer bestimmten Revision ab.
     *
     * Dies ermöglicht es, den exakten Zustand einer Entität zu einem bestimmten Punkt
     * in der Änderungshistorie zu sehen.
     *
     * @param <T> Der Typ der Entität
     * @param entityClass Die Klasse der Entität
     * @param id Die ID der Entität
     * @param revisionId Die Revisions-ID, zu der der Zustand abgerufen werden soll
     * @return Die Entität im Zustand der angegebenen Revision, oder null wenn nicht vorhanden
     */
    public <T> T getEntityAtRevision(Class<T> entityClass, Object id, int revisionId) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        return reader.find(entityClass, id, revisionId);
    }

    /**
     * Gibt die aktuelle Revisions-ID auf Basis des aktuellen Zeitstempels zurück.
     *
     * @return Die Revisions-Nummer des aktuellen Zeitstempels
     */
    public Number getCurrentRevisionId() {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        try {
            return reader.getRevisionNumberForDate(LocalDateTime.now());
        } catch (Exception e) {
            // No revisions exist yet (empty revinfo table)
            return null;
        }
    }

    @Transactional
    public AuditResetResult resetAuditLogs(String triggeredBy) {
        backupCommandService.createBackupAndAwait(triggeredBy);

        LocalDateTime cutoff = LocalDateTime.now().minus(auditRetentionDays, ChronoUnit.DAYS);

        @SuppressWarnings("unchecked")
        List<Integer> oldRevIds = entityManager.createNativeQuery(
                "SELECT id FROM audit.revinfo WHERE revtstmp < :cutoff")
                .setParameter("cutoff", cutoff)
                .getResultList();

        if (oldRevIds.isEmpty()) {
            return new AuditResetResult(0, cutoff);
        }

        @SuppressWarnings("unchecked")
        List<String> audTables = entityManager.createNativeQuery(
                "SELECT table_name FROM information_schema.tables " +
                "WHERE table_schema = 'audit' AND table_name LIKE '%\\_aud'")
                .getResultList();

        for (String table : audTables) {
            // NULL out revend references that point to revisions we are about to delete
            entityManager.createNativeQuery(
                    "UPDATE audit.\"" + table + "\" SET revend = NULL " +
                    "WHERE revend IN :ids")
                    .setParameter("ids", oldRevIds)
                    .executeUpdate();

            entityManager.createNativeQuery(
                    "DELETE FROM audit.\"" + table + "\" WHERE rev IN :ids")
                    .setParameter("ids", oldRevIds)
                    .executeUpdate();

            // Safety net: remove any rows whose rev no longer exists in revinfo
            // (guards against partial deletions leaving orphaned audit rows)
            entityManager.createNativeQuery(
                    "DELETE FROM audit.\"" + table + "\" " +
                    "WHERE rev NOT IN (SELECT id FROM audit.revinfo)")
                    .executeUpdate();
        }

        entityManager.createNativeQuery(
                "DELETE FROM audit.revchanges WHERE rev IN :ids")
                .setParameter("ids", oldRevIds)
                .executeUpdate();

        int deleted = entityManager.createNativeQuery(
                "DELETE FROM audit.revinfo WHERE id IN :ids")
                .setParameter("ids", oldRevIds)
                .executeUpdate();

        return new AuditResetResult(deleted, cutoff);
    }

    public record AuditResetResult(int deletedRevisions, LocalDateTime cutoff) {}
}