package com.salk.aris_backend.usermanagement.internal;

import com.salk.aris_backend.audit.api.AuditEntityRegistry;
import com.salk.aris_backend.usermanagement.internal.entity.Department;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.entity.RolePermission;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.UserDepartment;
import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class UserManagementAuditRegistrar {

    private final AuditEntityRegistry registry;

    UserManagementAuditRegistrar(AuditEntityRegistry registry) {
        this.registry = registry;
    }

    @EventListener(ApplicationReadyEvent.class)
    void registerAuditEntities() {
        registry.register("users",            User.class);
        registry.register("departments",      Department.class);
        registry.register("permissions",      Permission.class);
        registry.register("roles",            Role.class);
        registry.register("user_departments", UserDepartment.class);
        registry.register("user_roles",       UserRole.class);
        registry.register("role_permissions", RolePermission.class);
    }
}

