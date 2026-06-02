package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.common.RefreshUserSessionEvent;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.entity.RolePermission;
import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import com.salk.aris_backend.usermanagement.internal.repository.RolePermissionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RolePermissionService {

    private final RoleService roleService;
    private final PermissionService permissionService;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRoleService userRoleService;
    private final ApplicationEventPublisher eventPublisher;

    public RolePermissionService(
            RoleService roleService,
            PermissionService permissionService,
            RolePermissionRepository rolePermissionRepository,
            @Lazy UserRoleService userRoleService, // Lazy to prevent potential cycles
            ApplicationEventPublisher eventPublisher) {
        this.roleService = roleService;
        this.permissionService = permissionService;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRoleService = userRoleService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void addPermissionToRole(Long roleId, Long permissionId) {
        Role role = roleService.getRoleById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));

        Permission permission = permissionService.findById(permissionId)
                .orElseThrow(() -> new RuntimeException("Permission not found"));

        boolean exists = rolePermissionRepository.existsByRoleAndPermission(role, permission);

        if (!exists) {
            RolePermission rolePermission = new RolePermission();
            rolePermission.setRole(role);
            rolePermission.setPermission(permission);
            rolePermissionRepository.save(rolePermission);

            refreshSessionsForRole(roleId);
        }
    }

    @Transactional
    public void removePermissionFromRole(Long roleId, Long permissionId) {
        Role role = roleService.getRoleById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));

        Permission permission = permissionService.findById(permissionId)
                .orElseThrow(() -> new RuntimeException("Permission not found"));

        rolePermissionRepository.deleteByRoleAndPermission(role, permission);

        refreshSessionsForRole(roleId);
    }

    /**
     * Finds all users holding the modified role and refreshes their sessions.
     */
    private void refreshSessionsForRole(Long roleId) {
        List<UserRole> userRoles = userRoleService.getUsersByRole(roleId);

        userRoles.stream()
                .map(ur -> ur.getUser().getEmail())
                .distinct()
                .forEach(email -> eventPublisher.publishEvent(new RefreshUserSessionEvent(email)));
    }

    public record PermissionDTO(Long permissionId, String name, String description) {}

    public Set<PermissionDTO> getPermissionsByRoleId(Long roleId) {
        Role role = roleService.getRoleById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));

        return role.getRolePermissions().stream()
                .map(rp -> new PermissionDTO(
                        rp.getPermission().getPermissionId(),
                        rp.getPermission().getName(),
                        rp.getPermission().getDescription()))
                .collect(Collectors.toSet());
    }
}


