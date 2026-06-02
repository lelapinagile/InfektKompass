package com.salk.aris_backend.datamanagement.api.response;

public record TypeSummaryResponse(
        Long id,
        String name,
        String diagnosis,
        String duration,
        String comment
) {}
