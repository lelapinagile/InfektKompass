package com.salk.aris_backend.datamanagement.api.response;

import java.util.List;

public record TypeResponse(
        Long id,
        String name,
        String comment,
        String diagnosis,
        String duration,
        Long eventTypeId,
        Long superdivisionId,
        List<Long> systemIds,
        List<Long> commonPathogenIds,
        List<TreatmentResponse> treatments
) {
    /**
     * Calculates the total number of MedDoses across all Treatments.
     */
    public int getTotalMedDosesCount() {
        if (treatments == null || treatments.isEmpty()) return 1;
        return treatments.stream()
                .mapToInt(t -> (t.medDoses() != null && !t.medDoses().isEmpty())
                        ? t.medDoses().size()
                        : 1)
                .sum();
    }
}

