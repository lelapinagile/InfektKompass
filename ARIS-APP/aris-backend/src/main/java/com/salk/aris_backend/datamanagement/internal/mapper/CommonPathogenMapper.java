package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.CommonPathogenCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.CommonPathogenResponse;
import com.salk.aris_backend.datamanagement.api.response.TypeSummaryResponse;
import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public abstract class CommonPathogenMapper {

    // --- READ ---
    @Mapping(source = "id", target = "id")
    @Mapping(target = "types", expression = "java(extractTypes(entity))")
    public abstract CommonPathogenResponse toResponse(CommonPathogen entity);

    protected List<TypeSummaryResponse> extractTypes(CommonPathogen entity) {
        return entity.getTypeLinks().stream()
                .map(link -> new TypeSummaryResponse(
                        link.getType().getId(),
                        link.getType().getName(),
                        link.getType().getDiagnosis(),
                        link.getType().getDuration(),
                        link.getType().getComment()
                ))
                .sorted(Comparator.comparing(TypeSummaryResponse::name, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    // --- WRITE ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "typeLinks", ignore = true)
    public abstract CommonPathogen toEntity(CommonPathogenCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "typeLinks", ignore = true)
    public abstract void updateEntity(@MappingTarget CommonPathogen entity, CommonPathogenCreateRequest request);
}

