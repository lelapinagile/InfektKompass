package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.Treatment;
import org.springframework.data.jpa.domain.Specification;

public class TreatmentSpecification {
    public static Specification<Treatment> commentContains(String comment) {
        return (root, query, cb) -> (comment == null || comment.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("comment")), "%" + comment.toLowerCase() + "%");
    }

    public static Specification<Treatment> hasRank(Integer rank) {
        return (root, query, cb) -> rank == null ? cb.conjunction() :
                cb.equal(root.get("rank"), rank);
    }

    public static Specification<Treatment> hasType(Long typeId) {
        return (root, query, cb) -> typeId == null ? cb.conjunction() :
                cb.equal(root.get("type").get("typeId"), typeId);
    }
}

