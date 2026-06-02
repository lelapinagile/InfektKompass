package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.api.response.RouteResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.Route;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RouteMapper {
    RouteResponse toResponse(Route entity);
}



