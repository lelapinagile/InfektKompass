package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.usermanagement.internal.entity.*;
import com.salk.aris_backend.usermanagement.api.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserManagementReportAPIImpl implements UserManagementReportAPI {

    private final UserService userService;
    private final UserRoleService userRoleService;
    private final RoleService roleService;
    private final PermissionService permissionService;
    private final DepartmentService departmentService;

    public UserManagementReportAPIImpl(UserService userService,
                                       UserRoleService userRoleService,
                                       RoleService roleService,
                                       PermissionService permissionService,
                                       DepartmentService departmentService) {
        this.userService = userService;
        this.userRoleService = userRoleService;
        this.roleService = roleService;
        this.permissionService = permissionService;
        this.departmentService = departmentService;
    }

    @Override public List<?> getUsersPagedList(UserPageRequest r)           { return userService.getPagedList(r); }
    @Override public List<?> getUserRolesPagedList(UserRolePageRequest r)   { return userRoleService.getPagedList(r); }
    @Override public List<?> getRolesPagedList(RolePageRequest r)           { return roleService.getPagedList(r); }
    @Override public List<?> getPermissionsPagedList(PermissionPageRequest r) { return permissionService.getPagedList(r); }
    @Override public List<?> getDepartmentsPagedList(DepartmentPageRequest r) { return departmentService.getPagedList(r); }
}


