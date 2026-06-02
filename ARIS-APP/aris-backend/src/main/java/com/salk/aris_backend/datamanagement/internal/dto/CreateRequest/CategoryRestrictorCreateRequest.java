package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CategoryRestrictorCreateRequest {
    @NotBlank(message = "Category restrictor name is required")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Size(max = 50, message = "Color value must not exceed 50 characters")
    @Pattern(regexp = "^#[0-9A-Fa-f]{6}$|^[a-zA-Z]{1,30}$", message = "Must be a hex color (#RRGGBB) or a CSS color name")
    private String color;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
