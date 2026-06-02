package com.salk.aris_backend.datamanagement.internal.mapper;

import com.salk.aris_backend.datamanagement.api.response.CategoryRestrictorResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.CategoryRestrictor;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CategoryRestrictorMapper {
    CategoryRestrictorResponse toResponse(CategoryRestrictor entity);
}



