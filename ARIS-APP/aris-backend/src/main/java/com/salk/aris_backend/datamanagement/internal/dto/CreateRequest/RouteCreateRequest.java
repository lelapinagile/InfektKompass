package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RouteCreateRequest {
    private Long routeId;

    @NotBlank(message = "Route name is required")
    @Size(max = 100, message = "Route name must not exceed 100 characters")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getRouteId() {
        return routeId;
    }

    public void setRouteId(Long routeId) {
        this.routeId = routeId;
    }
}
