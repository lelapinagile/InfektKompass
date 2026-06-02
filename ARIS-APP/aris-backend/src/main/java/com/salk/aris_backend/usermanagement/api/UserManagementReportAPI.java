package com.salk.aris_backend.usermanagement.api;

import java.util.List;

/**
 * Public API for the usermanagement module, used by the report module.
 */
public interface UserManagementReportAPI {

    List<?> getUsersPagedList(UserPageRequest request);
    List<?> getUserRolesPagedList(UserRolePageRequest request);
    List<?> getRolesPagedList(RolePageRequest request);
    List<?> getPermissionsPagedList(PermissionPageRequest request);
    List<?> getDepartmentsPagedList(DepartmentPageRequest request);
}


