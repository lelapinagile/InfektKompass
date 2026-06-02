package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.MedDose;
import org.springframework.data.jpa.domain.Specification;

public class MedDoseSpecification {

    public static Specification<MedDose> doseContains(String dose) {
        return (root, query, cb) -> (dose == null || dose.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("dose")), "%" + dose.toLowerCase() + "%");
    }

    public static Specification<MedDose> hasTreatment(Long treatmentId) {
        return (root, query, cb) -> treatmentId == null ? cb.conjunction() :
                cb.equal(root.get("treatment").get("treatmentId"), treatmentId);
    }

    // New Specification: Exact match for AntiInfective ID
    public static Specification<MedDose> hasAntiinfectiveId(Long antiInfectivesId) {
        return (root, query, cb) -> antiInfectivesId == null ? cb.conjunction() :
                cb.equal(root.get("antiInfectives").get("id"), antiInfectivesId);
    }

    // New Specification: Partial case-insensitive match for Comment
    public static Specification<MedDose> commentContains(String comment) {
        return (root, query, cb) -> (comment == null || comment.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("comment")), "%" + comment.toLowerCase() + "%");
    }


}

