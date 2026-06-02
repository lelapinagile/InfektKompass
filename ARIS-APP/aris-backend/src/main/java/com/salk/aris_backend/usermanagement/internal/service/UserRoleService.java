package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.common.RefreshUserSessionEvent;
import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.usermanagement.api.UserRolePageRequest;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import com.salk.aris_backend.usermanagement.internal.repository.UserRoleRepository;
import com.salk.aris_backend.usermanagement.internal.specification.UserRoleSpecification;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class UserRoleService {

    private final UserRoleRepository userRoleRepository;
    private final UserService userService;
    private final RoleService roleService;
    private final ApplicationEventPublisher eventPublisher;

    public UserRoleService(UserRoleRepository userRoleRepository,
                           UserService userService,
                           RoleService roleService,
                           ApplicationEventPublisher eventPublisher) {
        this.userRoleRepository = userRoleRepository;
        this.userService = userService;
        this.roleService = roleService;
        this.eventPublisher = eventPublisher;
    }

    // ---------------- SEARCH & PAGINATION ----------------

    private Page<UserRole> getPage(UserRolePageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "grantedAt");
        List<Specification<UserRole>> specs = new ArrayList<>();

        if (request.getUserId() != null) {
            specs.add(UserRoleSpecification.hasUserId(request.getUserId()));
        }
        if (request.getRoleId() != null) {
            specs.add(UserRoleSpecification.hasRoleId(request.getRoleId()));
        }
        if (request.getGrantedFrom() != null) {
            specs.add(UserRoleSpecification.grantedBy(request.getGrantedFrom()));
        }

        Specification<UserRole> spec = PaginationUtils.combineSpecifications(specs, request);
        return userRoleRepository.findAll(spec, pageable);
    }

    public List<UserRole> getPagedList(UserRolePageRequest request) {
        return getPage(request).getContent();
    }

    public Page<UserRole> getPageForController(UserRolePageRequest request) {
        return getPage(request);
    }

    public int getPageCount(UserRolePageRequest request) {
        return getPage(request).getTotalPages();
    }

    // ---------------- ASSIGNMENT OPERATIONS ----------------

    @Transactional
    public UserRole assignRole(Long userId, Long roleId, Long grantedBy) {
        User user = userService.findById(userId);
        if (Boolean.TRUE.equals(user.getIsRootAdmin())) {
            throw new AccessDeniedException("Cannot assign roles to the root admin account");
        }
        Role role = roleService.findById(roleId);

        if (userRoleRepository.findByUserAndRole(user, role).isPresent()) {
            throw new IllegalStateException("User already has this role assigned");
        }

        UserRole userRole = new UserRole(user, role, grantedBy, LocalDateTime.now());
        UserRole savedRole = userRoleRepository.save(userRole);

        eventPublisher.publishEvent(new RefreshUserSessionEvent(user.getEmail()));

        return savedRole;
    }

    @Transactional
    public void revokeRole(Long userId, Long roleId) {
        User user = userService.findById(userId);
        if (Boolean.TRUE.equals(user.getIsRootAdmin())) {
            throw new AccessDeniedException("Cannot revoke roles from the root admin account");
        }
        Role role = roleService.findById(roleId);

        userRoleRepository.deleteByUserAndRole(user, role);

        eventPublisher.publishEvent(new RefreshUserSessionEvent(user.getEmail()));
    }

    // ---------------- QUERIES ----------------

    public List<UserRole> getRolesByUser(Long userId) {
        User user = userService.findById(userId);
        return userRoleRepository.findByUser(user);
    }

    public List<UserRole> getUsersByRole(Long roleId) {
        Role role = roleService.findById(roleId);
        return userRoleRepository.findByRole(role);
    }

    /**
     * Helper to get raw permission strings for a user, useful for security details
     */
    public Set<String> getUserPermissionNames(Long userId) {
        return userRoleRepository.findPermissionNamesByUserId(userId);
    }
}



