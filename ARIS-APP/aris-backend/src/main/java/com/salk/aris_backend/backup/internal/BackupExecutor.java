package com.salk.aris_backend.backup.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.List;
import java.util.stream.Collectors;

@Component
class BackupExecutor {

    private static final Logger log = LoggerFactory.getLogger(BackupExecutor.class);

    private final BackupRepository repository;

    BackupExecutor(BackupRepository repository) {
        this.repository = repository;
    }

    @Async("backupTaskExecutor")
    void runDump(Long recordId, String filePath, String filename, List<String> command, String pgPassword) {
        runDumpSync(recordId, filePath, filename, command, pgPassword);
    }

    BackupStatus runDumpSync(Long recordId, String filePath, String filename, List<String> command, String pgPassword) {
        BackupStatus newStatus = BackupStatus.FAILED;
        Long sizeBytes = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.environment().put("PGPASSWORD", pgPassword);
            pb.redirectErrorStream(false);

            Process process = pb.start();
            String stderr = new BufferedReader(new InputStreamReader(process.getErrorStream()))
                    .lines().collect(Collectors.joining("\n"));
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                log.error("pg_dump failed (exit {}): {}", exitCode, stderr);
            } else {
                File file = new File(filePath);
                sizeBytes = file.length();
                newStatus = BackupStatus.COMPLETE;
                log.info("Backup complete: {} ({} bytes)", filename, sizeBytes);
            }
        } catch (Exception e) {
            log.error("Backup execution error for record {}: {}", recordId, e.getMessage(), e);
        }
        updateRecord(recordId, newStatus, sizeBytes);
        return newStatus;
    }

    @Transactional
    void updateRecord(Long recordId, BackupStatus status, Long sizeBytes) {
        repository.findById(recordId).ifPresent(r -> {
            r.setStatus(status);
            if (sizeBytes != null) r.setSizeBytes(sizeBytes);
            repository.save(r);
        });
    }

    @Async("backupTaskExecutor")
    void runRestore(Long recordId, List<String> terminateCommand, List<String> restoreCommand,
                    String pgPassword) {
        log.warn("Starting database restore from backup record {}", recordId);
        try {
            ProcessBuilder termPb = new ProcessBuilder(terminateCommand);
            termPb.environment().put("PGPASSWORD", pgPassword);
            termPb.redirectErrorStream(true);
            Process termProcess = termPb.start();
            String termOutput = new BufferedReader(new InputStreamReader(termProcess.getInputStream()))
                    .lines().collect(Collectors.joining("\n"));
            int termExit = termProcess.waitFor();
            log.info("pg_terminate_backend result (exit {}): {}", termExit, termOutput);

            ProcessBuilder restorePb = new ProcessBuilder(restoreCommand);
            restorePb.environment().put("PGPASSWORD", pgPassword);
            restorePb.redirectErrorStream(false);
            Process restoreProcess = restorePb.start();
            String stderr = new BufferedReader(new InputStreamReader(restoreProcess.getErrorStream()))
                    .lines().collect(Collectors.joining("\n"));
            int restoreExit = restoreProcess.waitFor();

            if (restoreExit != 0) {
                log.error("pg_restore failed (exit {}): {}", restoreExit, stderr);
                return;
            }
            log.warn("pg_restore completed. Initiating JVM shutdown for clean restart.");
        } catch (Exception e) {
            log.error("Restore execution error for record {}: {}", recordId, e.getMessage(), e);
            return;
        }
        System.exit(0);
    }
}
