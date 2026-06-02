package com.salk.aris_backend.usermanagement.api;

public record DepartmentResponse(
        Long departmentId,
        String name,
        String comment,
        Long parentDepartmentId
) {}


