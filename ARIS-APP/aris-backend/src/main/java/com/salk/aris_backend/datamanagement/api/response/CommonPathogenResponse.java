package com.salk.aris_backend.datamanagement.api.response;

import java.util.List;

public record CommonPathogenResponse(
        Long id,
        String name,
        List<TypeSummaryResponse> types
) {}

