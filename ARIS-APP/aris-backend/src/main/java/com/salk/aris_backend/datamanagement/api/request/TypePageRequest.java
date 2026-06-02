package com.salk.aris_backend.datamanagement.api.request;

import com.salk.aris_backend.common.BasePageRequest;

public class TypePageRequest extends BasePageRequest {
    private String name;
    private Long eventTypeId;
    private Long systemId;
    private Long superdivisionId;
    private String diagnosis;
    private String duration;
    private Boolean isRoot;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getEventTypeId() { return eventTypeId; }
    public void setEventTypeId(Long eventTypeId) { this.eventTypeId = eventTypeId; }
    public Long getSystemId() { return systemId; }
    public void setSystemId(Long systemId) { this.systemId = systemId; }
    public Long getSuperdivisionId() { return superdivisionId; }
    public void setSuperdivisionId(Long superdivisionId) { this.superdivisionId = superdivisionId; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public Boolean getIsRoot() { return isRoot; }
    public void setIsRoot(Boolean isRoot) { this.isRoot = isRoot; }
}

