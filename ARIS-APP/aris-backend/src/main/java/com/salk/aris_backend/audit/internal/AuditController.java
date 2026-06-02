package com.salk.aris_backend.audit.internal;

import com.salk.aris_backend.audit.api.AuditEntityRegistry;
import com.salk.aris_backend.common.AuthorityDefinitions.CanAuditSnapshotRead;
import com.salk.aris_backend.common.AuthorityDefinitions.CanAuditHistoryRead;
import com.salk.aris_backend.common.AuthorityDefinitions.CanAuditLogsReset;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
@Tag(name = "Audit", description = "Endpunkte für den Audit-Trail – liefert historische Revisionen von Entitäten via Hibernate Envers")
class AuditController {

    private final AuditService auditService;
    private final AuditEntityRegistry entityRegistry;

    AuditController(AuditService auditService, AuditEntityRegistry entityRegistry) {
        this.auditService = auditService;
        this.entityRegistry = entityRegistry;
    }

    @Operation(
        summary = "Aktuelle Revisions-ID",
        description = "Gibt die aktuell höchste Hibernate-Envers-Revisions-ID zurück."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Aktuelle Revisions-ID erfolgreich abgerufen")
    })
    @CanAuditSnapshotRead
    @GetMapping("/current-revision")
    public Number getCurrentRevisionId() {
        return auditService.getCurrentRevisionId();
    }

    @Operation(
        summary = "Gesamtzustand zu einer Revision",
        description = "Gibt alle auditierten Entitäten im Zustand der angegebenen Revision zurück, gruppiert nach Entitätstyp."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Snapshot erfolgreich abgerufen"),
        @ApiResponse(responseCode = "400", description = "Ungültige Revisions-ID")
    })
    @CanAuditSnapshotRead
    @GetMapping("/revision/{revId}")
    public Map<String, List<Object>> getEverythingAtRevision(
            @Parameter(description = "Revisions-ID (Hibernate-Envers-Revisionsnummer)", required = true)
            @PathVariable int revId) {
        return auditService.getEverythingAtRevision(revId);
    }

    @Operation(
        summary = "Änderungshistorie einer Entität",
        description = "Gibt alle aufgezeichneten Revisionen einer bestimmten Entität (identifiziert durch Typ-Pfad und ID) zurück."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historie erfolgreich abgerufen"),
        @ApiResponse(responseCode = "400", description = "Entitätstyp nicht auditiert oder ungültige ID")
    })
    @CanAuditHistoryRead
    @GetMapping("/{entityPath}/{id}")
    public List<? extends AuditHistoryDTO<?>> getHistory(
            @Parameter(description = "URL-Pfad-Schlüssel der Entität (z. B. 'antiinfective', 'user')", required = true)
            @PathVariable String entityPath,
            @Parameter(description = "Primärschlüssel der Entität", required = true)
            @PathVariable Long id) {
        Class<?> entityClass = resolve(entityPath);
        return fetchHistoryHelper(entityClass, id);
    }

    @Operation(
        summary = "Entität zu einer bestimmten Revision",
        description = "Gibt den Zustand einer einzelnen Entität zum Zeitpunkt der angegebenen Revision zurück."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Revision erfolgreich abgerufen"),
        @ApiResponse(responseCode = "400", description = "Entitätstyp nicht auditiert oder ungültige Parameter"),
        @ApiResponse(responseCode = "404", description = "Entität oder Revision nicht gefunden")
    })
    @CanAuditHistoryRead
    @GetMapping("/{entityPath}/{id}/revision/{revId}")
    public Object getRevision(
            @Parameter(description = "URL-Pfad-Schlüssel der Entität", required = true)
            @PathVariable String entityPath,
            @Parameter(description = "Primärschlüssel der Entität", required = true)
            @PathVariable Long id,
            @Parameter(description = "Revisions-ID", required = true)
            @PathVariable int revId) {
        Class<?> entityClass = resolve(entityPath);
        return auditService.getEntityAtRevision(entityClass, id, revId);
    }

    @Operation(
        summary = "Reset audit logs",
        description = "Deletes Hibernate Envers audit rows older than the server-configured retention window. " +
                      "Requires a completed backup to have been created today."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Audit logs reset successfully"),
        @ApiResponse(responseCode = "409", description = "No backup exists for today")
    })
    @CanAuditLogsReset
    @PostMapping("/reset")
    public ResponseEntity<AuditService.AuditResetResult> resetAuditLogs(
            @AuthenticationPrincipal UserDetails user) {
        AuditService.AuditResetResult result = auditService.resetAuditLogs(user.getUsername());
        return ResponseEntity.ok(result);
    }

    private Class<?> resolve(String entityPath) {
        Class<?> entityClass = entityRegistry.getRegisteredEntities().get(entityPath.toLowerCase());
        if (entityClass == null) {
            throw new IllegalArgumentException("Entity not audited: " + entityPath);
        }
        return entityClass;
    }

    private <T> List<AuditHistoryDTO<T>> fetchHistoryHelper(Class<T> clazz, Object id) {
        return auditService.getEntityHistory(clazz, id);
    }
}
