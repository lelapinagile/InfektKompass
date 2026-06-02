package com.salk.aris_backend.usermanagement.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a department.
 * Using a dedicated DTO avoids exposing JPA entity internals to the API layer.
 */
public class DepartmentCreateRequest {
    @NotBlank(message = "Department name is required")
    @Size(max = 100, message = "Department name must not exceed 100 characters")
    private String name;

    @Size(max = 2000, message = "Comment must not exceed 2000 characters")
    private String comment;

    private Long parentDepartmentId;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Long getParentDepartmentId() { return parentDepartmentId; }
    public void setParentDepartmentId(Long parentDepartmentId) { this.parentDepartmentId = parentDepartmentId; }
}

