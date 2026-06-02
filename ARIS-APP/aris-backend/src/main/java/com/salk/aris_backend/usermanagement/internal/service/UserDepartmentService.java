package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.usermanagement.internal.entity.Department;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.UserDepartment;
import com.salk.aris_backend.usermanagement.internal.repository.UserDepartmentRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class UserDepartmentService {

    private final UserDepartmentRepository userDepartmentRepository;
    private final UserService userService;
    private final DepartmentService departmentService;

    public UserDepartmentService(UserDepartmentRepository userDepartmentRepository,
                                 @Lazy UserService userService,
                                 @Lazy DepartmentService departmentService) {
        this.userDepartmentRepository = userDepartmentRepository;
        this.userService = userService;
        this.departmentService = departmentService;
    }

    public UserDepartment addUserToDepartment(Long userId, Long departmentId) {
        User user = userService.findById(userId);

        Department department = departmentService.getDepartmentById(departmentId)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));

        boolean exists = !userDepartmentRepository.findByUserAndDepartment(user, department).isEmpty();
        if (exists) {
            throw new IllegalArgumentException("User is already in this department");
        }

        UserDepartment membership = new UserDepartment();
        membership.setUser(user);
        membership.setDepartment(department);
        membership.setJoinedAt(LocalDateTime.now());

        return userDepartmentRepository.save(membership);
    }

    public void removeUserFromDepartment(Long userId, Long departmentId) {
        User user = userService.findById(userId);
        Department department = departmentService.getDepartmentById(departmentId)
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));

        List<UserDepartment> memberships = userDepartmentRepository.findByUserAndDepartment(user, department);
        if (memberships.isEmpty()) {
            throw new IllegalArgumentException("Membership not found");
        }
        userDepartmentRepository.deleteAll(memberships);
    }

    public List<UserDepartment> getUsersInDepartment(Long departmentId) {
        return userDepartmentRepository.findByDepartmentDepartmentId(departmentId);
    }

    public List<UserDepartment> getDepartmentsForUser(Long userId) {
        return userDepartmentRepository.findByUserUserId(userId);
    }
}

