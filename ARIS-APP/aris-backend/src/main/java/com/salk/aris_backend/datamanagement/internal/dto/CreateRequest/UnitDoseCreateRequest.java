package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import java.util.List;

public class UnitDoseCreateRequest {
    private Long id;
    private Long antiInfectivesId;
    private Long categoryRestrictorId;

    @jakarta.validation.constraints.NotBlank(message = "Unit dose name is required")
    @jakarta.validation.constraints.Size(max = 200, message = "Unit dose name must not exceed 200 characters")
    private String name;

    @jakarta.validation.constraints.Size(max = 5000, message = "Comment must not exceed 5000 characters")
    private String comment;

    @jakarta.validation.constraints.Size(max = 500, message = "Adult dose must not exceed 500 characters")
    private String adultDose;

    @jakarta.validation.constraints.Size(max = 500, message = "High dose must not exceed 500 characters")
    private String highDose;

    private List<Long> routeIds;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAntiInfectivesId() { return antiInfectivesId; }
    public void setAntiInfectivesId(Long antiInfectivesId) { this.antiInfectivesId = antiInfectivesId; }
    public Long getCategoryRestrictorId() { return categoryRestrictorId; }
    public void setCategoryRestrictorId(Long categoryRestrictorId) { this.categoryRestrictorId = categoryRestrictorId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public List<Long> getRouteIds() { return routeIds; }
    public void setRouteIds(List<Long> routeIds) { this.routeIds = routeIds; }
    public String getAdultDose() { return adultDose; }
    public void setAdultDose(String adultDose) { this.adultDose = adultDose; }
    public String getHighDose() { return highDose; }
    public void setHighDose(String highDose) { this.highDose = highDose; }
}