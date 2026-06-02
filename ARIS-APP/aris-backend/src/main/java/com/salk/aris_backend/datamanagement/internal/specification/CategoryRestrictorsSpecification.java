package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.CategoryRestrictor;
import org.springframework.data.jpa.domain.Specification;

public class CategoryRestrictorsSpecification {

    public static Specification<CategoryRestrictor> hasColor(String color) {
        return (root, query, cb) -> {
            if (color == null || color.isBlank()) return cb.conjunction();
            return cb.like(cb.lower(root.get("color")), "%" + color.toLowerCase() + "%");
        };
    }

    public static Specification<CategoryRestrictor> hasDescription(String description) {
        return (root, query, cb) -> {
            if (description == null || description.isBlank()) return cb.conjunction();
            return cb.like(cb.lower(root.get("description")), "%" + description.toLowerCase() + "%");
        };
    }

    public static Specification<CategoryRestrictor> hasName(String name) {
        return (root, query, cb) -> {
            if (name == null || name.isBlank()) return cb.conjunction();
            return cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
        };
    }
}

