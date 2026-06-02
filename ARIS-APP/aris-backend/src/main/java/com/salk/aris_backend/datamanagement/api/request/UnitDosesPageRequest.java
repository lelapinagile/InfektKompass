package com.salk.aris_backend.datamanagement.api.request;

import com.salk.aris_backend.common.BasePageRequest;

public class UnitDosesPageRequest extends BasePageRequest {

    private String name;
    private String adultDose;
    private String highDose;
    private String comment;
    private String route;
    private String activeIngredient;
    private Long antiInfectiveId;
    private Long categoryRestrictorId;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAdultDose() { return adultDose; }
    public void setAdultDose(String adultDose) { this.adultDose = adultDose; }
    public String getHighDose() { return highDose; }
    public void setHighDose(String highDose) { this.highDose = highDose; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public String getActiveIngredient() { return activeIngredient; }
    public void setActiveIngredient(String activeIngredient) { this.activeIngredient = activeIngredient; }
    public Long getAntiInfectiveId() { return antiInfectiveId; }
    public void setAntiInfectiveId(Long antiInfectiveId) { this.antiInfectiveId = antiInfectiveId; }
    public Long getCategoryRestrictorId() { return categoryRestrictorId; }
    public void setCategoryRestrictorId(Long categoryRestrictorId) { this.categoryRestrictorId = categoryRestrictorId; }
}

