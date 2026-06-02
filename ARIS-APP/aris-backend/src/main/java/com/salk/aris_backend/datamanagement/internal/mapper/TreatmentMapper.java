package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentCreateRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentFullCreateRequest;
import com.salk.aris_backend.datamanagement.api.response.TreatmentResponse; // Assumed
import com.salk.aris_backend.datamanagement.internal.entity.Treatment;
import com.salk.aris_backend.datamanagement.internal.entity.Type;
import com.salk.aris_backend.datamanagement.internal.service.TypeService;
import org.mapstruct.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

@Mapper(
        componentModel = "spring",
        uses = {MedDoseMapper.class}
)
public abstract class TreatmentMapper {

    @Lazy
    @Autowired
    protected TypeService typeService;

    // --- READ ---
    @Mapping(source = "id", target = "id")
    @Mapping(source = "medDoses", target = "medDoses")
    @Mapping(source = "type.id", target = "typeId")
    public abstract TreatmentResponse toResponse(Treatment entity);

    // --- WRITE (Simple) ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "medDoses", ignore = true) // Ignored in simple create to avoid overwrite
    @Mapping(target = "type", source = "typeId", qualifiedByName = "idToType")
    public abstract Treatment toEntity(TreatmentCreateRequest request);

    // --- WRITE (Full/Update) ---
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "type", ignore = true) // Usually managed by context
    @Mapping(target = "medDoses", ignore = true) // Managed by Service logic to merge/orphan-remove
    public abstract void updateEntity(@MappingTarget Treatment entity, TreatmentFullCreateRequest request);

    @Named("idToType")
    protected Type idToType(Long id) {
        if (id == null) return null;
        return typeService.findById(id);
    }
}



