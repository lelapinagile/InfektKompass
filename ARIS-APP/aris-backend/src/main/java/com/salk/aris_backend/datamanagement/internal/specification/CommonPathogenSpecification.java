package com.salk.aris_backend.datamanagement.internal.specification;

import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import org.springframework.data.jpa.domain.Specification;

public class CommonPathogenSpecification {

    public static Specification<CommonPathogen> nameContains(String name) {
        return (root, query, cb) -> (name == null || name.isBlank()) ? cb.conjunction() :
                cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }
}

