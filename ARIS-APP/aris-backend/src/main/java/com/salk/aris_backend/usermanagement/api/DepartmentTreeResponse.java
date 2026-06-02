package com.salk.aris_backend.usermanagement.api;

import java.util.List;

public class DepartmentTreeResponse {
    private Long departmentId;
    private String name;
    private String comment;
    private Long parentDepartmentId;
    private List<DepartmentTreeResponse> children;

    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Long getParentDepartmentId() { return parentDepartmentId; }
    public void setParentDepartmentId(Long parentDepartmentId) { this.parentDepartmentId = parentDepartmentId; }

    public List<DepartmentTreeResponse> getChildren() { return children; }
    public void setChildren(List<DepartmentTreeResponse> children) { this.children = children; }
}

