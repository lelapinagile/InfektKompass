package com.salk.aris_backend.datamanagement.api.response;

import java.util.Set;

public record UnitDoseResponse(
        Long id,
        String name,
        String adultDose,
        String highDose,
        String comment,
        Set<RouteResponse> routes,
        CategoryRestrictorResponse categoryRestrictor
) {}

