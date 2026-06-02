package com.salk.aris_backend.usermanagement.internal;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.service.PermissionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Order(1)
@Component
public class PermissionDataInserter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PermissionDataInserter.class);

    private final PermissionService permissionService;

    public PermissionDataInserter(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        syncPermissions();
        removeStalePermissions();
    }

    private void syncPermissions() {
        for (AuthorityDefinitions.Authorities auth : AuthorityDefinitions.Authorities.values()) {
            Optional<Permission> existing = permissionService.findByName(auth.name());
            if (existing.isEmpty()) {
                Permission permission = new Permission();
                permission.setName(auth.name());
                permission.setDescription(auth.getDescription());
                permissionService.save(permission);
                log.info("Inserted missing permission: {} ({})", auth.name(), auth.getDescription());
            }
        }
    }

    /**
     * Removes any Permission rows whose name is no longer defined in AuthorityDefinitions.
     * This handles renames (e.g. ADMIN_USER_READ → USER_READ): the old row is deleted and
     * any RolePermission entries linking to it are cascade-deleted as well.
     */
    private void removeStalePermissions() {
        Set<String> defined = Arrays.stream(AuthorityDefinitions.Authorities.values())
                .map(Enum::name)
                .collect(Collectors.toSet());

        permissionService.getAllPermissions().stream()
                .filter(p -> !defined.contains(p.getName()))
                .forEach(p -> {
                    log.info("Removing stale permission: {}", p.getName());
                    permissionService.delete(p.getPermissionId());
                });
    }
}
