package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

public class MedDoseCreateRequest {

    private Long id;

    @jakarta.validation.constraints.NotBlank(message = "Dose is required")
    @jakarta.validation.constraints.Size(max = 500, message = "Dose must not exceed 500 characters")
    private String dose;

    private Integer rank;

    @jakarta.validation.constraints.Size(max = 5000, message = "Comment must not exceed 5000 characters")
    private String comment;

    private Long antiInfectivesId;
    private Long treatmentId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDose() {
        return dose;
    }

    public void setDose(String dose) {
        this.dose = dose;
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public Long getAntiInfectivesId() {
        return antiInfectivesId;
    }

    public void setAntiInfectivesId(Long antiInfectivesId) {
        this.antiInfectivesId = antiInfectivesId;
    }

    public Long getTreatmentId() {
        return treatmentId;
    }

    public void setTreatmentId(Long treatmentId) {
        this.treatmentId = treatmentId;
    }
}