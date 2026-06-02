package com.salk.aris_backend.backup.api;

/**
 * Public API for the backup module — exposes backup creation for other modules.
 */
public interface BackupCommandService {

    /**
     * Triggers a MANUAL backup and blocks until it either completes or fails.
     *
     * @param triggeredBy username of the user requesting the backup
     * @throws IllegalStateException if pg_dump exits non-zero; no-ops silently when backup is disabled
     */
    void createBackupAndAwait(String triggeredBy);
}
