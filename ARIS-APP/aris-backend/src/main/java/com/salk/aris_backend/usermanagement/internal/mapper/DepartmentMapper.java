package com.salk.aris_backend.usermanagement.internal.mapper;

import com.salk.aris_backend.usermanagement.api.DepartmentResponse;
import com.salk.aris_backend.usermanagement.internal.entity.Department;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public abstract class DepartmentMapper {

    @Mapping(target = "parentDepartmentId", expression = "java(entity.getParentDepartment() != null ? entity.getParentDepartment().getDepartmentId() : null)")
    public abstract DepartmentResponse toResponse(Department entity);
}




