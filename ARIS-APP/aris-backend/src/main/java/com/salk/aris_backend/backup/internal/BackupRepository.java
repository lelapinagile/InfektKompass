package com.salk.aris_backend.backup.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

interface BackupRepository extends JpaRepository<BackupRecord, Long> {

    List<BackupRecord> findAllByOrderByCreatedAtDesc();

    List<BackupRecord> findByTypeOrderByCreatedAtAsc(BackupType type);

    boolean existsByCreatedAtAfterAndStatusIn(Instant threshold, List<BackupStatus> statuses);
}
