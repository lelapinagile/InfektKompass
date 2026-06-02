package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.AntiInfectiveFullCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.AntiInfectiveResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        uses = {UnitDoseMapper.class}
)
public abstract class AntiInfectiveMapper {

    @Mapping(source = "id", target = "id")
    public abstract AntiInfectiveResponse toResponse(AntiInfective entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "unitDoses", source = "unitDoses")
    public abstract AntiInfective toEntity(AntiInfectiveFullCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "unitDoses", ignore = true)
    public abstract void updateEntity(@MappingTarget AntiInfective entity, AntiInfectiveFullCreateRequest request);

    @AfterMapping
    protected void linkChildren(@MappingTarget AntiInfective parent) {
        if (parent.getUnitDoses() != null) {
            parent.getUnitDoses().forEach(child -> child.setAntiInfective(parent));
        }
    }
}



