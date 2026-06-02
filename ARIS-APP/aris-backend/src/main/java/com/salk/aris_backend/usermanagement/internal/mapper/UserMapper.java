package com.salk.aris_backend.usermanagement.internal.mapper;

import com.salk.aris_backend.usermanagement.api.UserResponse;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public abstract class UserMapper {

    public abstract UserResponse toResponse(User entity);
}




