package com.salk.aris_backend.backup.internal;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "backup_records", schema = "backup")
public class BackupRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String filename;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupType type;

    @Column(name = "created_by", length = 250)
    private String createdBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupStatus status;

    public BackupRecord() {}

    public BackupRecord(String filename, String filePath, BackupType type, String createdBy) {
        this.filename = filename;
        this.filePath = filePath;
        this.type = type;
        this.createdBy = createdBy;
        this.status = BackupStatus.PENDING;
    }

    public Long getId() { return id; }
    public String getFilename() { return filename; }
    public String getFilePath() { return filePath; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public BackupType getType() { return type; }
    public void setType(BackupType type) { this.type = type; }
    public String getCreatedBy() { return createdBy; }
    public BackupStatus getStatus() { return status; }
    public void setStatus(BackupStatus status) { this.status = status; }
}
