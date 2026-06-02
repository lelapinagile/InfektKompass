package com.salk.aris_backend.datamanagement.api.response;

import java.util.List;

public record TreatmentResponse(
        Long id,
        String comment,
        int rank,
        Long typeId,
        List<MedDoseResponse> medDoses
) {}

