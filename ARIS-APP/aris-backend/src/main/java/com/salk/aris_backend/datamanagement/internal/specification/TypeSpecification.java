package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.Type;
import org.springframework.data.jpa.domain.Specification;

public class TypeSpecification {
    public static Specification<Type> nameContains(String name) {
        return (root, query, cb) -> (name == null || name.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Type> hasEventType(Long eventTypeId) {
        return (root, query, cb) -> eventTypeId == null ? cb.conjunction() :
                cb.equal(root.get("eventType").get("id"), eventTypeId);
    }

    public static Specification<Type> hasSystem(Long systemId) {
        return (root, query, cb) -> {
            if (systemId == null) return cb.conjunction();
            // Join with systemLinks, then join with system
            return cb.equal(root.join("systemLinks").get("system").get("id"), systemId);
        };
    }
    public static Specification<Type> hasSuperdivision(Long superdivisionId) {
        return (root, query, cb) -> superdivisionId == null ? cb.conjunction() :
                cb.equal(root.get("parentType").get("id"), superdivisionId);
    }

    public static Specification<Type> isRoot() {
        return (root, query, cb) -> cb.isNull(root.get("parentType"));
    }

    public static Specification<Type> diagnosisContains(String diagnosis) {
        return (root, query, cb) -> (diagnosis == null || diagnosis.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("diagnosis")), "%" + diagnosis.toLowerCase() + "%");
    }

    public static Specification<Type> durationContains(String duration) {
        return (root, query, cb) -> (duration == null || duration.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("duration")), "%" + duration.toLowerCase() + "%");
    }
}

