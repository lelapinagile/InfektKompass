package com.salk.aris_backend.datamanagement.api.response;

import java.util.List;

public class TypeTreeResponse {
    private Long id;
    private String name;
    private List<TypeTreeResponse> childTypes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public List<TypeTreeResponse> getChildTypes() { return childTypes; }
    public void setChildTypes(List<TypeTreeResponse> childTypes) { this.childTypes = childTypes; }
}

