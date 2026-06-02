package com.salk.aris_backend.backup.api;

/**
 * Public API for the backup module — exposes read-only queries
 * that other modules (e.g. audit) may depend on.
 */
public interface BackupQueryService {

    /** Returns true if at least one COMPLETE backup was created today (UTC). */
    boolean hasTodayBackup();
}
