package com.salk.aris_backend.usermanagement.internal.repository;

import com.salk.aris_backend.usermanagement.internal.entity.UserDepartment;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserDepartmentRepository extends JpaRepository<UserDepartment, Long> {

    // List all memberships for a given department
    List<UserDepartment> findByDepartmentDepartmentId(Long departmentId);

    // List all memberships for a given user
    List<UserDepartment> findByUserUserId(Long userId);

    // Find by User and Department objects
    List<UserDepartment> findByUserAndDepartment(User user, Department department);
}

