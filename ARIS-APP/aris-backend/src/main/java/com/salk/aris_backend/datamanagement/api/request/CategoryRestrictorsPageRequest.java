package com.salk.aris_backend.datamanagement.api.request;

import com.salk.aris_backend.common.BasePageRequest;

public class CategoryRestrictorsPageRequest extends BasePageRequest {
    private String name;
    private String color;
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

