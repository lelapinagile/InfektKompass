package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDose;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

public class UnitDosesSpecification {

    public static Specification<UnitDose> hasName(String name) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<UnitDose> hasAdultDose(String adultDose) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("adultDose")), "%" + adultDose.toLowerCase() + "%");
    }

    public static Specification<UnitDose> hasHighDose(String highDose) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("highDose")), "%" + highDose.toLowerCase() + "%");
    }

    public static Specification<UnitDose> hasComment(String comment) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("comment")), "%" + comment.toLowerCase() + "%");
    }

    public static Specification<UnitDose> hasAntiInfectiveId(Long id) {
        return (root, query, cb) -> cb.equal(root.get("antiInfective").get("id"), id);
    }

    public static Specification<UnitDose> hasActiveIngredient(String activeIngredient) {
        return (root, query, cb) -> cb.like(cb.lower(root.get("antiInfective").get("activeIngredient")), "%" + activeIngredient.toLowerCase() + "%");
    }

    public static Specification<UnitDose> hasCategoryRestrictorId(Long restrictorId) {
        return (root, query, cb) -> {
            if (restrictorId == null) return cb.conjunction();
            return cb.equal(root.get("categoryRestrictor").get("id"), restrictorId);
        };
    }

    public static Specification<UnitDose> hasRoute(String routeName) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<Object, Object> routeJoin = root.join("routeLinks").join("route");
            return cb.like(cb.lower(routeJoin.get("name")), "%" + routeName.toLowerCase() + "%");
        };
    }
}

