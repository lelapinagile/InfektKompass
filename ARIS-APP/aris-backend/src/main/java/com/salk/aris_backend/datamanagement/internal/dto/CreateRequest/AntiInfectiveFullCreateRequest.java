package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class AntiInfectiveFullCreateRequest {
    @NotBlank(message = "Active ingredient is required")
    @Size(max = 250, message = "Active ingredient must not exceed 250 characters")
    private String activeIngredient;

    @Valid
    private List<UnitDoseCreateRequest> unitDoses;

    public String getActiveIngredient() { return activeIngredient; }
    public void setActiveIngredient(String activeIngredient) { this.activeIngredient = activeIngredient; }
    public List<UnitDoseCreateRequest> getUnitDoses() { return unitDoses; }
    public void setUnitDoses(List<UnitDoseCreateRequest> unitDoses) { this.unitDoses = unitDoses; }
}