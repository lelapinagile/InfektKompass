package com.salk.aris_backend.usermanagement.internal.mapper;

import com.salk.aris_backend.usermanagement.api.RoleResponse;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public abstract class RoleMapper {

    public abstract RoleResponse toResponse(Role entity);
}




