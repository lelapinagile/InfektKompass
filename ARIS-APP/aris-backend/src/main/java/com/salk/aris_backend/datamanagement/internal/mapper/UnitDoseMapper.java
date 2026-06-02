package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.UnitDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.RouteResponse;
import com.salk.aris_backend.datamanagement.api.response.UnitDoseResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDose;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDoseRouteLink;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {RouteMapper.class, CategoryRestrictorMapper.class})
public interface UnitDoseMapper {

    @Mapping(target = "routes", source = "routeLinks")
    @Mapping(target = "categoryRestrictor", source = "categoryRestrictor")
    UnitDoseResponse toResponse(UnitDose entity);

    default RouteResponse mapLinkToRoute(UnitDoseRouteLink link) {
        if (link == null || link.getRoute() == null) {
            return null;
        }
        return new RouteResponse(
                link.getRoute().getId(),
                link.getRoute().getName()
        );
    }

    @Mapping(target = "id", source = "id")
    @Mapping(target = "antiInfective", ignore = true)
    @Mapping(target = "routeLinks", ignore = true)
    @Mapping(target = "categoryRestrictor", ignore = true)
    UnitDose toEntity(UnitDoseCreateRequest request);
}



