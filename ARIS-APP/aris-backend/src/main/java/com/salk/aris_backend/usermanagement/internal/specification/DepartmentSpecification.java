package com.salk.aris_backend.usermanagement.internal.specification;

import com.salk.aris_backend.usermanagement.internal.entity.Department;
import org.springframework.data.jpa.domain.Specification;

public class DepartmentSpecification {

    public static Specification<Department> nameContains(String name) {
        return (root, query, cb) -> (name == null || name.isBlank())
                ? cb.conjunction()
                : cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Department> hasParent(Long parentId) {
        return (root, query, cb) -> (parentId == null)
                ? cb.conjunction()
                : cb.equal(root.get("parentDepartment").get("departmentId"), parentId);
    }

    public static Specification<Department> isRoot() {
        return (root, query, cb) -> cb.isNull(root.get("parentDepartment"));
    }
}

