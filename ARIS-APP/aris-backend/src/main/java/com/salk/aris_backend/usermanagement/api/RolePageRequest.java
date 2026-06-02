package com.salk.aris_backend.usermanagement.api;

import com.salk.aris_backend.common.BasePageRequest;

public class RolePageRequest extends BasePageRequest {

    private String name;

    // Getters & Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
