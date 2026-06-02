package com.salk.aris_backend.report.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ReportTemplateRequest {

    @NotBlank(message = "Display name is required")
    @Size(max = 200)
    private String displayName;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Entity types are required")
    private List<String> entityTypes;

    /** Required on create. On update, null/blank = keep existing content. */
    private String content;

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getEntityTypes() { return entityTypes; }
    public void setEntityTypes(List<String> entityTypes) { this.entityTypes = entityTypes; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
