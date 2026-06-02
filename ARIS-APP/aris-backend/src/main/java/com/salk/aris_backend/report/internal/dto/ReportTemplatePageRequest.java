package com.salk.aris_backend.report.internal.dto;

import com.salk.aris_backend.common.BasePageRequest;
import jakarta.validation.constraints.Size;

public class ReportTemplatePageRequest extends BasePageRequest {

    @Size(max = 200)
    private String displayName;

    /** null = all; true = user-uploaded; false = system templates */
    private Boolean custom;

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public Boolean getCustom() { return custom; }
    public void setCustom(Boolean custom) { this.custom = custom; }
}
