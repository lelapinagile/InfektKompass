package com.salk.aris_backend.usermanagement.internal.specification;

import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import org.springframework.data.jpa.domain.Specification;

public class UserRoleSpecification {

    public static Specification<UserRole> hasUserId(Long userId) {
        return (root, query, cb) -> userId == null ? null :
                cb.equal(root.get("user").get("userId"), userId);
    }

    public static Specification<UserRole> hasRoleId(Long roleId) {
        return (root, query, cb) -> roleId == null ? null :
                cb.equal(root.get("role").get("roleId"), roleId);
    }

    public static Specification<UserRole> grantedBy(Long grantedFromId) {
        return (root, query, cb) -> grantedFromId == null ? null :
                cb.equal(root.get("grantedFrom"), grantedFromId);
    }
}

