package com.salk.aris_backend.datamanagement.api.request;

import com.salk.aris_backend.common.BasePageRequest;

public class AntiInfectivesPageRequest extends BasePageRequest {

    private String activeIngredient;
    private String route;
    private String unitDose;
    private Long categoryRestrictorId;

    public String getActiveIngredient() { return activeIngredient; }
    public void setActiveIngredient(String activeIngredient) { this.activeIngredient = activeIngredient; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public String getUnitDose() { return unitDose; }
    public void setUnitDose(String unitDose) { this.unitDose = unitDose; }
    public Long getCategoryRestrictorId() { return categoryRestrictorId; }
    public void setCategoryRestrictorId(Long categoryRestrictorId) { this.categoryRestrictorId = categoryRestrictorId; }
}

