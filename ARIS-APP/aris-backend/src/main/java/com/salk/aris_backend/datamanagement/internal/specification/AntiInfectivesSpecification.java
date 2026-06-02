package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDose;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Join;

public class AntiInfectivesSpecification {

    public static Specification<AntiInfective> hasActiveIngredient(String activeIngredient) {
        return (root, query, cb) -> {
            if (activeIngredient == null || activeIngredient.isBlank()) return cb.conjunction();
            return cb.like(cb.lower(root.get("activeIngredient")), "%" + activeIngredient.toLowerCase() + "%");
        };
    }

    public static Specification<AntiInfective> hasUnitDose(String unitDose) {
        return (root, query, cb) -> {
            if (unitDose == null || unitDose.isBlank()) return cb.conjunction();
            query.distinct(true);
            Join<AntiInfective, UnitDose> unitDosesJoin = root.join("unitDoses");
            return cb.like(cb.lower(unitDosesJoin.get("name")), "%" + unitDose.toLowerCase() + "%");
        };
    }

    public static Specification<AntiInfective> hasCategoryRestrictorId(Long restrictorId) {
        return (root, query, cb) -> {
            if (restrictorId == null) return cb.conjunction();
            query.distinct(true);
            Join<AntiInfective, UnitDose> unitDosesJoin = root.join("unitDoses");
            return cb.equal(unitDosesJoin.get("categoryRestrictor").get("id"), restrictorId);
        };
    }

    public static Specification<AntiInfective> hasRoute(String route) {
        return (root, query, cb) -> {
            if (route == null || route.isBlank()) return cb.conjunction();
            query.distinct(true);

            // Navigation: AntiInfective -> UnitDose -> UnitDoseRouteLink -> Route
            Join<Object, Object> unitDosesJoin = root.join("unitDoses");
            Join<Object, Object> linkJoin = unitDosesJoin.join("routeLinks");
            Join<Object, Object> routeJoin = linkJoin.join("route");

            return cb.like(cb.lower(routeJoin.get("name")), "%" + route.toLowerCase() + "%");
        };
    }
}

