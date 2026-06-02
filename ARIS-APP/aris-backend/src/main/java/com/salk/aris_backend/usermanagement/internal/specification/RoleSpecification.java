package com.salk.aris_backend.usermanagement.internal.specification;

import com.salk.aris_backend.usermanagement.internal.entity.Role;
import org.springframework.data.jpa.domain.Specification;

public class RoleSpecification {

    public static Specification<Role> hasName(String name) {
        return (root, query, cb) ->
                name == null || name.trim().isEmpty()
                        ? cb.conjunction()
                        : cb.like(
                        cb.lower(root.get("name")),
                        "%" + name.toLowerCase() + "%"
                );
    }
}


