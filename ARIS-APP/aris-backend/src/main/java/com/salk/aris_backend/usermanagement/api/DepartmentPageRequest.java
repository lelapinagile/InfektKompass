package com.salk.aris_backend.usermanagement.api;

import com.salk.aris_backend.common.BasePageRequest;

public class DepartmentPageRequest extends BasePageRequest {

    private Boolean isRoot;
    private String name;
    private Long parentId;

    public DepartmentPageRequest() {}

    public Boolean getIsRoot() { return isRoot; }
    public void setIsRoot(Boolean isRoot) { this.isRoot = isRoot; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
}
