package com.salk.aris_backend.audit.internal;

import java.time.LocalDateTime;

public class AuditHistoryDTO<T> {
    private T entity;
    private int revisionId;
    private LocalDateTime timestamp;
    private String modifiedBy;
    private String revisionType;

    public AuditHistoryDTO() {
    }

    public AuditHistoryDTO(T entity, int revisionId, LocalDateTime timestamp, String modifiedBy, String revisionType) {
        this.entity = entity;
        this.revisionId = revisionId;
        this.timestamp = timestamp;
        this.modifiedBy = modifiedBy;
        this.revisionType = revisionType;
    }

    public T getEntity() {
        return entity;
    }

    public void setEntity(T entity) {
        this.entity = entity;
    }

    public int getRevisionId() {
        return revisionId;
    }

    public void setRevisionId(int revisionId) {
        this.revisionId = revisionId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getModifiedBy() {
        return modifiedBy;
    }

    public void setModifiedBy(String modifiedBy) {
        this.modifiedBy = modifiedBy;
    }

    public String getRevisionType() {
        return revisionType;
    }

    public void setRevisionType(String revisionType) {
        this.revisionType = revisionType;
    }
}