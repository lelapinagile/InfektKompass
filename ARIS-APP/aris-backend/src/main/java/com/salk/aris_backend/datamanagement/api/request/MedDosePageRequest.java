package com.salk.aris_backend.datamanagement.api.request;

import com.salk.aris_backend.common.BasePageRequest;

public class MedDosePageRequest extends BasePageRequest {
    private String dose;
    private Long treatmentId;
    private Long antiInfectiveId;
    private String comment;

    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }
    public Long getTreatmentId() { return treatmentId; }
    public void setTreatmentId(Long treatmentId) { this.treatmentId = treatmentId; }

    public Long getAntiInfectiveId() {
        return antiInfectiveId;
    }

    public void setAntiInfectiveId(Long antiInfectiveId) {
        this.antiInfectiveId = antiInfectiveId;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}

