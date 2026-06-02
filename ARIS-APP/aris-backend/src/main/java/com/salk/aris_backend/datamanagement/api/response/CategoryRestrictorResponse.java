package com.salk.aris_backend.datamanagement.api.response;

public record CategoryRestrictorResponse(
        Long id,
        String name,
        String color,
        String description
) {}

