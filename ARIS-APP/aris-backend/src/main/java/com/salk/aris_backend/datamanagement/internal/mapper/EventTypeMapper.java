package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.EventTypeCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.EventTypeResponse; // Assumed
import com.salk.aris_backend.datamanagement.internal.entity.EventType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public abstract class EventTypeMapper {

    // --- READ ---
    @Mapping(source = "id", target = "id")
    public abstract EventTypeResponse toResponse(EventType entity);

    // --- WRITE ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "types", ignore = true)
    public abstract EventType toEntity(EventTypeCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "types", ignore = true)
    public abstract void updateEntity(@MappingTarget EventType entity, EventTypeCreateRequest request);
}



