package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TypeCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.CommonPathogenResponse;
import com.salk.aris_backend.datamanagement.api.response.TypeResponse; // Assumed
import com.salk.aris_backend.datamanagement.api.response.TypeTreeResponse;
import com.salk.aris_backend.datamanagement.internal.entity.*;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.*;
import com.salk.aris_backend.datamanagement.internal.entity.System;
import com.salk.aris_backend.datamanagement.internal.service.EventTypeService;
import com.salk.aris_backend.datamanagement.internal.service.SystemService;
import com.salk.aris_backend.datamanagement.internal.service.TypeService;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(
        componentModel = "spring",
        uses = {TreatmentMapper.class, CommonPathogenMapper.class, SystemMapper.class}
)
public abstract class TypeMapper {


    @Autowired
    protected EventTypeService eventTypeService;
    @Autowired
    protected SystemService systemService;
    @Autowired
    @Lazy
    protected TypeService typeService;

    // ---------------- READ ----------------
    @Mapping(source = "id", target = "id")
    @Mapping(source = "eventType.id", target = "eventTypeId")
    @Mapping(source = "parentType.id", target = "superdivisionId")
    // Custom mappings for link tables
    @Mapping(target = "systemIds", expression = "java(mapSystemLinksToIds(entity.getSystemLinks()))")
    @Mapping(target = "commonPathogenIds", expression = "java(mapPathogenLinks(entity.getPathogenLinks()))")
    @Mapping(target = "treatments", source = "treatments")
    public abstract TypeResponse toResponse(Type entity);


    @Mapping(source = "childTypes", target = "childTypes")
    public abstract TypeTreeResponse toTreeResponse(Type entity);

    // ---------------- WRITE ----------------
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "eventType", source = "eventTypeId", qualifiedByName = "idToEventType")
    @Mapping(target = "parentType", source = "parentTypeId", qualifiedByName = "idToParentType")
    @Mapping(target = "treatments", ignore = true) // Handled in Service
    @Mapping(target = "pathogenLinks", ignore = true) // Handled in Service
    @Mapping(target = "systemLinks", ignore = true) // Handled in AfterMapping
    @Mapping(target = "childTypes", ignore = true)
    public abstract Type toEntity(TypeCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "eventType", source = "eventTypeId", qualifiedByName = "idToEventType")
    @Mapping(target = "parentType", source = "parentTypeId", qualifiedByName = "idToParentType")
    @Mapping(target = "treatments", ignore = true)
    @Mapping(target = "pathogenLinks", ignore = true)
    @Mapping(target = "systemLinks", ignore = true)
    @Mapping(target = "childTypes", ignore = true)
    public abstract void updateEntity(@MappingTarget Type entity, TypeCreateRequest request);

    // ---------------- AFTER MAPPING ----------------
    /**
     * Manually handles the M:N System links during creation/update
     */
    @AfterMapping
    protected void linkSystems(@MappingTarget Type type, TypeCreateRequest request) {
        if (request.getSystemIds() == null) return;

        type.getSystemLinks().clear();
        for (Long sysId : request.getSystemIds()) {
            System sys = systemService.findById(sysId);
            TypeSystemLink link = new TypeSystemLink();
            link.setType(type);
            link.setSystem(sys);
            type.getSystemLinks().add(link);
        }
    }

    // ---------------- HELPERS ----------------
    protected List<Long> mapSystemLinksToIds(java.util.Set<TypeSystemLink> links) {
        if (links == null) return List.of();
        return links.stream().map(l -> l.getSystem().getId()).collect(Collectors.toList());
    }

    protected List<Long> mapPathogenLinks(java.util.Set<TypeCommonPathogenLink> links) {
        if (links == null) return List.of();
        return links.stream()
                .map(l -> l.getCommonPathogen().getId())
                .collect(Collectors.toList());
    }

    @Named("idToEventType")
    protected EventType idToEventType(Long id) {
        if (id == null) return null;
        return eventTypeService.findById(id);
    }

    @Named("idToParentType")
    protected Type idToParentType(Long id) {
        if (id == null) return null;
        return typeService.findById(id);
    }
}




