package com.salk.aris_backend.usermanagement.internal.specification;

import com.salk.aris_backend.usermanagement.internal.entity.*;
import com.salk.aris_backend.usermanagement.api.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

public class UserSpecification {

    public static Specification<User> hasFirstname(String firstname) {
        return (root, query, cb) -> (firstname == null || firstname.isEmpty()) ? null :
                cb.like(cb.lower(root.get("firstname")), "%" + firstname.toLowerCase() + "%");
    }

    public static Specification<User> hasLastname(String lastname) {
        return (root, query, cb) -> (lastname == null || lastname.isEmpty()) ? null :
                cb.like(cb.lower(root.get("lastname")), "%" + lastname.toLowerCase() + "%");
    }

    public static Specification<User> hasEmail(String email) {
        return (root, query, cb) -> (email == null || email.isEmpty()) ? null :
                cb.like(cb.lower(root.get("email")), "%" + email.toLowerCase() + "%");
    }

    public static Specification<User> isEnabled(Boolean enabled) {
        return (root, query, cb) -> (enabled == null) ? null :
                cb.equal(root.get("isEnabled"), enabled);
    }

    /**
     * Filters users who have a specific role assigned.
     * Assumes a 'userRoles' field exists in the User entity.
     */
    public static Specification<User> hasRole(Long roleId) {
        return (root, query, cb) -> {
            if (roleId == null) return null;
            // Ensure distinct results to avoid duplicate rows from joins
            query.distinct(true);
            Join<User, UserRole> userRoles = root.join("userRoles", JoinType.INNER);
            return cb.equal(userRoles.get("role").get("roleId"), roleId);
        };
    }

    public static Specification<User> isNotRootAdmin() {
        return (root, query, cb) -> cb.equal(root.get("isRootAdmin"), false);
    }

    /**
     * Filters users who have a specific permission through any of their roles.
     * Path: User -> UserRole -> Role -> RolePermission -> Permission
     */
    public static Specification<User> hasPermission(Long permissionId) {
        return (root, query, cb) -> {
            if (permissionId == null) return null;
            query.distinct(true);

            // Join through the relationship chain
            Join<User, UserRole> userRoles = root.join("userRoles", JoinType.INNER);
            Join<UserRole, Role> role = userRoles.join("role", JoinType.INNER);
            Join<Role, RolePermission> rolePermissions = role.join("rolePermissions", JoinType.INNER);
            Join<RolePermission, Permission> permission = rolePermissions.join("permission", JoinType.INNER);

            return cb.equal(permission.get("permissionId"), permissionId);
        };
    }
}


