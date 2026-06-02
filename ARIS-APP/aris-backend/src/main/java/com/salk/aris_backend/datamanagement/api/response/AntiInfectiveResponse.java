package com.salk.aris_backend.datamanagement.api.response;

import java.util.Set;

public record AntiInfectiveResponse(
        Long id,
        String activeIngredient,
        Set<UnitDoseResponse> unitDoses
) {}

