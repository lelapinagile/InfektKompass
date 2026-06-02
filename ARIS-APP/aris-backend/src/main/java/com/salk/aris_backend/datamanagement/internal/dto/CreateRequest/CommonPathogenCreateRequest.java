package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.Size;

public class CommonPathogenCreateRequest {
    private Long id;

    @Size(max = 70, message = "Pathogen name must not exceed 70 characters")
    private String name;

    public CommonPathogenCreateRequest() {}

    public CommonPathogenCreateRequest(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
