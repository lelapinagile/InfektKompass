package com.salk.aris_backend.report.internal.dto;

import java.time.Instant;
import java.util.List;

public class ReportTemplateInfo {
    private Long id;
    private String displayName;
    private String description;
    private List<String> entityTypes;
    private boolean custom;
    private Instant createdAt;

    public ReportTemplateInfo(Long id, String displayName, String description, List<String> entityTypes, boolean custom, Instant createdAt) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.entityTypes = entityTypes;
        this.custom = custom;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public List<String> getEntityTypes() { return entityTypes; }
    public boolean isCustom() { return custom; }
    public Instant getCreatedAt() { return createdAt; }
}
