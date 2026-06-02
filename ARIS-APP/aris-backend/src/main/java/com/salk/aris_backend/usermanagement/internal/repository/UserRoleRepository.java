package com.salk.aris_backend.usermanagement.internal.repository;

import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Long>, JpaSpecificationExecutor<UserRole> {

    @Query("SELECT p.name FROM UserRole ur " +
            "JOIN ur.role r " +
            "JOIN r.rolePermissions rp " +
            "JOIN rp.permission p " +
            "WHERE ur.user.userId = :userId")
    Set<String> findPermissionNamesByUserId(@Param("userId") Long userId);

    List<UserRole> findByUser(User user);

    List<UserRole> findByRole(Role role);

    Optional<UserRole> findByUserAndRole(User user, Role role);

    void deleteByUserAndRole(User user, Role role);
}

