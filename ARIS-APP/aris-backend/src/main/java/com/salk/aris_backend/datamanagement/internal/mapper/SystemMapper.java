package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.SystemCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.SystemResponse; // Assumed
import com.salk.aris_backend.datamanagement.internal.entity.System;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public abstract class SystemMapper {

    // --- READ ---
    @Mapping(target = "id", source = "id")
    public abstract SystemResponse toResponse(System entity);

    // --- WRITE ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "typeLinks", ignore = true)
    public abstract System toEntity(SystemCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "typeLinks", ignore = true)
    public abstract void updateEntity(@MappingTarget System entity, SystemCreateRequest request);
}



