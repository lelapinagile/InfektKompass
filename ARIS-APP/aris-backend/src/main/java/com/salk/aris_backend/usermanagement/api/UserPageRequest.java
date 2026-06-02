package com.salk.aris_backend.usermanagement.api;

import com.salk.aris_backend.common.BasePageRequest;

public class UserPageRequest extends BasePageRequest {

    private String firstname;
    private String lastname;
    private String email;
    private Long roleId;
    private Long permissionId;

    public String getFirstname() { return firstname; }
    public void setFirstname(String firstname) { this.firstname = firstname; }

    public String getLastname() { return lastname; }
    public void setLastname(String lastname) { this.lastname = lastname; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public Long getPermissionId() { return permissionId; }
    public void setPermissionId(Long permissionId) { this.permissionId = permissionId; }
}
