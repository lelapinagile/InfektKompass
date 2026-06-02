package com.salk.aris_backend.usermanagement.internal.test;

import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.service.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Order(3)
@Component
@Profile("test")
public class UserTestDataInserter implements CommandLineRunner {
    private final UserService userService;
    private final PermissionService permissionService;
    private final RoleService roleService;
    private final RolePermissionService rolePermissionService;
    private final UserRoleService userRoleService;
    private final PasswordEncoder encoder;

    public UserTestDataInserter(UserService userService,
                                PermissionService permissionService,
                                RoleService roleService,
                                RolePermissionService rolePermissionService,
                                UserRoleService userRoleService,
                                PasswordEncoder encoder) {
        this.userService = userService;
        this.permissionService = permissionService;
        this.roleService = roleService;
        this.rolePermissionService = rolePermissionService;
        this.userRoleService = userRoleService;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        Permission ping = permissionService.findByName("PING")
                .orElseGet(() -> {
                    Permission p = new Permission();
                    p.setName("PING");
                    p.setDescription("Basic connectivity test");
                    return permissionService.savePermission(p);
                });

        Permission adminAccess = permissionService.findByName("ADMIN_ACCESS")
                .orElseGet(() -> {
                    Permission p = new Permission();
                    p.setName("ADMIN_ACCESS");
                    p.setDescription("Full system access");
                    return permissionService.savePermission(p);
                });

        Permission reportAccess = permissionService.findByName("REPORT_ACCESS")
                .orElseGet(() -> {
                    Permission p = new Permission();
                    p.setName("REPORT_ACCESS");
                    p.setDescription("Allows generating and previewing clinical reports");
                    return permissionService.savePermission(p);
                });

        Role adminRole = getOrCreateRole("Administrator", "Full system administrator", adminAccess, reportAccess, ping);
        Role managerRole = getOrCreateRole("Manager", "Department manager with restricted access", reportAccess, ping);
        Role supportRole = getOrCreateRole("Support", "Basic support and connectivity access", ping);

        createTestUser("Johnny", "Test", "johnny_test@sigma.com", adminRole);
        createTestUser("Mario", "Manager", "mario_manager@sigma.com", managerRole);
        createTestUser("Simon", "Support", "simon_support@sigma.com", supportRole);
    }

    /**
     * Helper to find or create a role and link specified permissions to it.
     */
    private Role getOrCreateRole(String name, String description, Permission... permissions) {
        Role role = roleService.getAllRoles().stream()
                .filter(r -> r.getName().equals(name))
                .findFirst()
                .orElseGet(() -> {
                    Role r = new Role();
                    r.setName(name);
                    r.setDescription(description);
                    return roleService.createRole(r);
                });

        for (Permission p : permissions) {
            try {
                rolePermissionService.addPermissionToRole(role.getRoleId(), p.getPermissionId());
            } catch (Exception e) {
                // Ignore if permission is already linked
            }
        }
        return role;
    }

    /**
     * Helper to create a user and assign a specific role.
     */
    private void createTestUser(String first, String last, String email, Role role) {
        userService.getUserByEmail(email).ifPresentOrElse(
                existingUser -> {
                    // If user exists, ensure they have the role
                    assignRoleIfMissing(existingUser, role);
                },
                () -> {
                    User user = new User();
                    user.setFirstname(first);
                    user.setLastname(last);
                    user.setEmail(email);
                    user.setIsEnabled(true);
                    user.setCompletedSignup(true);
                    user.setPwdhash(encoder.encode("password"));

                    User savedUser = userService.createUser(user);
                    assignRoleIfMissing(savedUser, role);
                }
        );
    }

    private void assignRoleIfMissing(User user, Role role) {
        boolean hasRole = userRoleService.getRolesByUser(user.getUserId()).stream()
                .anyMatch(ur -> ur.getRole().getRoleId().equals(role.getRoleId()));

        if (!hasRole) {
            // Using 1L as a placeholder for the system/admin ID granting the role
            userRoleService.assignRole(user.getUserId(), role.getRoleId(), 1L);
        }
    }
}

