package com.salk.aris_backend.datamanagement.api.response;

import com.salk.aris_backend.datamanagement.api.response.AntiInfectiveResponse;

public record MedDoseResponse(
        Long id,
        String dose,
        Integer rank,
        String comment,
        Long antiInfectiveId
) {}



