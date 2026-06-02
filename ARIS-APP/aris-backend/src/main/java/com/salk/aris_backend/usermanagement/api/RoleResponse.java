package com.salk.aris_backend.usermanagement.api;

public record RoleResponse(
        Long roleId,
        String name,
        String description
) {}


