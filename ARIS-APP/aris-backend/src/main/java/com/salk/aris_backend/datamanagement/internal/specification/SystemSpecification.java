package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.System;
import org.springframework.data.jpa.domain.Specification;

public class SystemSpecification {

    public static Specification<System> nameContains(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) return cb.conjunction();
            return cb.like(cb.lower(root.get("name")), "%" + keyword.toLowerCase() + "%");
        };
    }

    public static Specification<System> commentContains(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.isBlank()) return cb.conjunction();
            return cb.like(cb.lower(root.get("comment")), "%" + keyword.toLowerCase() + "%");
        };
    }
}

