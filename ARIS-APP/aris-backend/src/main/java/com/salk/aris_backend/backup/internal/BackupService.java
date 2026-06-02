package com.salk.aris_backend.backup.internal;

import com.salk.aris_backend.backup.api.BackupCommandService;
import com.salk.aris_backend.backup.api.BackupQueryService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
class BackupService implements BackupQueryService, BackupCommandService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter FILENAME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss");

    private final BackupRepository repository;
    private final BackupExecutor executor;
    private final BackupConfig config;

    @Value("${spring.datasource.url}")
    private String jdbcUrl;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    BackupService(BackupRepository repository, BackupExecutor executor, BackupConfig config) {
        this.repository = repository;
        this.executor = executor;
        this.config = config;
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void createBackupAndAwait(String triggeredBy) {
        if (!config.enabled()) {
            log.info("Backup disabled (backup.enabled=false); skipping pre-reset backup");
            return;
        }
        PgParams pg = parseJdbcUrl();
        String timestamp = LocalDateTime.now(ZoneOffset.UTC).format(FILENAME_FMT);
        String filename = "salk_infekt_kompass_" + timestamp + "_MANUAL.dump";
        String filePath = config.dir() + "/" + filename;

        BackupRecord record = new BackupRecord(filename, filePath, BackupType.MANUAL, triggeredBy);
        record = repository.saveAndFlush(record);

        List<String> command = List.of(
                "pg_dump",
                "--format=custom",
                "--host=" + pg.host(),
                "--port=" + pg.port(),
                "--username=" + dbUsername,
                "--dbname=" + pg.dbName(),
                "--file=" + filePath
        );
        BackupStatus status = executor.runDumpSync(record.getId(), filePath, filename, command, dbPassword);
        if (status != BackupStatus.COMPLETE) {
            throw new IllegalStateException("Backup failed; audit log reset aborted.");
        }
    }

    @Transactional
    public BackupRecord createBackup(BackupType type, String username) {
        if (!config.enabled()) {
            throw new IllegalStateException("Backup is disabled in this environment (backup.enabled=false)");
        }
        PgParams pg = parseJdbcUrl();
        String timestamp = LocalDateTime.now(ZoneOffset.UTC).format(FILENAME_FMT);
        String filename = "salk_infekt_kompass_" + timestamp + "_" + type.name() + ".dump";
        String filePath = config.dir() + "/" + filename;

        BackupRecord record = new BackupRecord(filename, filePath, type, username);
        record = repository.saveAndFlush(record);

        List<String> command = List.of(
                "pg_dump",
                "--format=custom",
                "--host=" + pg.host(),
                "--port=" + pg.port(),
                "--username=" + dbUsername,
                "--dbname=" + pg.dbName(),
                "--file=" + filePath
        );
        executor.runDump(record.getId(), filePath, filename, command, dbPassword);
        return record;
    }

    @Transactional
    public BackupRecord uploadBackup(MultipartFile file, String username) throws IOException {
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.endsWith(".dump")) {
            throw new IllegalArgumentException("Only .dump files are accepted");
        }
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }
        Path target = Paths.get(config.dir(), originalName);
        Files.createDirectories(target.getParent());
        file.transferTo(target);

        BackupRecord record = new BackupRecord(originalName, target.toString(), BackupType.UPLOADED, username);
        record.setSizeBytes(file.getSize());
        record.setStatus(BackupStatus.COMPLETE);
        return repository.save(record);
    }

    public List<BackupRecord> listBackups() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    public Resource downloadBackup(Long id) throws MalformedURLException {
        BackupRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Backup not found: " + id));
        Path path = Paths.get(record.getFilePath());
        if (!Files.exists(path)) {
            throw new IllegalStateException("Backup file not found on disk: " + record.getFilename());
        }
        return new UrlResource(path.toUri());
    }

    public void initiateRestore(Long id) {
        BackupRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Backup not found: " + id));
        if (record.getStatus() != BackupStatus.COMPLETE) {
            throw new IllegalStateException("Cannot restore from a backup with status: " + record.getStatus());
        }
        if (!new File(record.getFilePath()).exists()) {
            throw new IllegalStateException("Backup file not found on disk: " + record.getFilename());
        }

        PgParams pg = parseJdbcUrl();

        List<String> terminateCommand = List.of(
                "psql",
                "--host=" + pg.host(),
                "--port=" + pg.port(),
                "--username=" + dbUsername,
                "--dbname=" + pg.dbName(),
                "--command=SELECT pg_terminate_backend(pid) FROM pg_stat_activity " +
                           "WHERE datname = '" + pg.dbName() + "' AND pid <> pg_backend_pid();"
        );

        List<String> restoreCommand = List.of(
                "pg_restore",
                "--clean",
                "--if-exists",
                "--host=" + pg.host(),
                "--port=" + pg.port(),
                "--username=" + dbUsername,
                "--dbname=" + pg.dbName(),
                record.getFilePath()
        );

        executor.runRestore(record.getId(), terminateCommand, restoreCommand, dbPassword);
    }

    @Transactional
    public void deleteBackup(Long id) {
        BackupRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Backup not found: " + id));
        File file = new File(record.getFilePath());
        if (file.exists() && !file.delete()) {
            log.warn("Could not delete backup file: {}", record.getFilePath());
        }
        repository.delete(record);
    }

    public boolean hasTodayBackup() {
        Instant startOfDay = LocalDateTime.now(ZoneOffset.UTC)
                .toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        return repository.existsByCreatedAtAfterAndStatusIn(
                startOfDay, List.of(BackupStatus.COMPLETE));
    }

    // ── Scheduled ─────────────────────────────────────────────────────────────

    @Scheduled(cron = "${backup.cron:0 0 2 * * *}")
    public void scheduledBackupTick() {
        if (!config.enabled()) {
            return;
        }
        log.info("Scheduled backup starting");
        createBackup(BackupType.SCHEDULED, "scheduler");
        pruneScheduledBackups();
    }

    @Transactional
    public void pruneScheduledBackups() {
        List<BackupRecord> scheduled = repository.findByTypeOrderByCreatedAtAsc(BackupType.SCHEDULED);
        int excess = scheduled.size() - config.retentionCount();
        if (excess <= 0) return;
        List<BackupRecord> toDelete = scheduled.subList(0, excess);
        for (BackupRecord r : toDelete) {
            File f = new File(r.getFilePath());
            if (f.exists() && !f.delete()) {
                log.warn("Could not delete pruned backup file: {}", r.getFilePath());
            }
            repository.delete(r);
            log.info("Pruned old scheduled backup: {}", r.getFilename());
        }
    }

    // ── Startup reconciliation ─────────────────────────────────────────────────

    @PostConstruct
    @Transactional
    public void reconcileOnStartup() {
        Path backupDir = Paths.get(config.dir());
        if (!Files.exists(backupDir)) {
            log.info("Backup directory {} does not exist, skipping reconciliation", config.dir());
            return;
        }

        Set<String> knownFiles = repository.findAllByOrderByCreatedAtDesc()
                .stream().map(BackupRecord::getFilename).collect(Collectors.toSet());

        File[] dumpFiles = backupDir.toFile().listFiles(
                f -> f.isFile() && f.getName().endsWith(".dump"));
        if (dumpFiles != null) {
            for (File f : dumpFiles) {
                if (!knownFiles.contains(f.getName())) {
                    BackupRecord record = new BackupRecord(
                            f.getName(), f.getAbsolutePath(), BackupType.UPLOADED, "system");
                    record.setSizeBytes(f.length());
                    record.setStatus(BackupStatus.COMPLETE);
                    record.setCreatedAt(Instant.ofEpochMilli(f.lastModified()));
                    repository.save(record);
                    log.info("Reconciled orphan backup file: {}", f.getName());
                }
            }
        }

        // Reconcile terminal-state mismatches
        List<BackupRecord> all = repository.findAllByOrderByCreatedAtDesc();
        for (BackupRecord r : all) {
            boolean fileExists = new File(r.getFilePath()).exists();
            if (r.getStatus() == BackupStatus.COMPLETE && !fileExists) {
                r.setStatus(BackupStatus.FAILED);
                repository.save(r);
                log.warn("Backup file missing on disk, marked FAILED: {}", r.getFilename());
            } else if (r.getStatus() == BackupStatus.PENDING) {
                if (fileExists) {
                    r.setSizeBytes(new File(r.getFilePath()).length());
                    r.setStatus(BackupStatus.COMPLETE);
                    repository.save(r);
                    log.info("Resolved stale PENDING backup as COMPLETE: {}", r.getFilename());
                } else {
                    r.setStatus(BackupStatus.FAILED);
                    repository.save(r);
                    log.warn("Resolved stale PENDING backup as FAILED (no file): {}", r.getFilename());
                }
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PgParams parseJdbcUrl() {
        // jdbc:postgresql://host:port/dbname
        String stripped = jdbcUrl.replace("jdbc:postgresql://", "");
        int slash = stripped.indexOf('/');
        String hostPort = stripped.substring(0, slash);
        String dbName = stripped.substring(slash + 1);
        String[] parts = hostPort.split(":");
        String host = parts[0];
        int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 5432;
        return new PgParams(host, port, dbName);
    }

    private record PgParams(String host, int port, String dbName) {}
}
