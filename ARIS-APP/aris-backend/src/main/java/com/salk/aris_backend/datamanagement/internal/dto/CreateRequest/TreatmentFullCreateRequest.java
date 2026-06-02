package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.Valid;

import java.util.List;

public class TreatmentFullCreateRequest extends TreatmentCreateRequest {
    @Valid
    private List<MedDoseCreateRequest> medDoses;

    public List<MedDoseCreateRequest> getMedDoses() { return medDoses; }
    public void setMedDoses(List<MedDoseCreateRequest> medDoses) { this.medDoses = medDoses; }
}