package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.MedDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.MedDoseResponse; // Assumed
import com.salk.aris_backend.datamanagement.internal.entity.MedDose;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import com.salk.aris_backend.datamanagement.internal.service.AntiInfectiveService;
import com.salk.aris_backend.datamanagement.internal.service.TreatmentService;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring")
public abstract class MedDoseMapper {

    @Autowired
    protected AntiInfectiveService antiInfectiveService;
    // --- READ ---
    @Mapping(source = "id", target = "id")
    @Mapping(source = "antiInfective.id", target = "antiInfectiveId")
    public abstract MedDoseResponse toResponse(MedDose entity);

    // --- WRITE ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "treatment", ignore = true) // Handled by parent or service
    @Mapping(target = "antiInfective", source = "antiInfectivesId", qualifiedByName = "idToAntiInfective")
    public abstract MedDose toEntity(MedDoseCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "treatment", ignore = true)
    @Mapping(target = "antiInfective", source = "antiInfectivesId", qualifiedByName = "idToAntiInfective")
    public abstract void updateEntity(@MappingTarget MedDose entity, MedDoseCreateRequest request);

    // --- HELPERS ---
    @Named("idToAntiInfective")
    protected AntiInfective idToAntiInfective(Long id) {
        if (id == null) return null;
        return antiInfectiveService.findById(id);
    }
}



