package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class TypeCreateRequest {
    @NotBlank(message = "Type name is required")
    @Size(max = 200, message = "Type name must not exceed 200 characters")
    private String name;

    @Size(max = 5000, message = "Comment must not exceed 5000 characters")
    private String comment;

    @Size(max = 500, message = "Duration must not exceed 500 characters")
    private String duration;

    @Size(max = 5000, message = "Diagnosis must not exceed 5000 characters")
    private String diagnosis;

    private Long eventTypeId;
    private List<Long> systemIds;
    private Long parentTypeId;

    @Valid
    private List<CommonPathogenCreateRequest> commonPathogens;

    @Valid
    private List<TreatmentFullCreateRequest> treatments;

    // ----------------- Getters and Setters -----------------

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public Long getEventTypeId() { return eventTypeId; }
    public void setEventTypeId(Long eventTypeId) { this.eventTypeId = eventTypeId; }
    public List<Long> getSystemIds() { return systemIds; }
    public void setSystemIds(List<Long> systemIds) { this.systemIds = systemIds; }
    public Long getParentTypeId() { return parentTypeId; }
    public void setParentTypeId(Long parentTypeId) { this.parentTypeId = parentTypeId; }

    public List<CommonPathogenCreateRequest> getCommonPathogens() { return commonPathogens; }
    public void setCommonPathogens(List<CommonPathogenCreateRequest> commonPathogens) { this.commonPathogens = commonPathogens; }

    public List<TreatmentFullCreateRequest> getTreatments() { return treatments; }
    public void setTreatments(List<TreatmentFullCreateRequest> treatments) { this.treatments = treatments; }
}


