package com.salk.aris_backend.usermanagement.api;

import com.salk.aris_backend.common.BasePageRequest;

/**
 * DTO for handling pagination and filtering for User-Role assignments.
 * Extends BasePageRequest to support standard pagination and sorting.
 */
public class UserRolePageRequest extends BasePageRequest {

    private Long userId;      // Filter by specific User
    private Long roleId;      // Filter by specific Role
    private Long grantedFrom; // Filter by the ID of the person who granted the role

    public UserRolePageRequest() {
        // Default sort by grantedAt to see the most recent assignments first
        this.setSortBy("grantedAt");
        this.setAscending(false);
    }

    // region Getters and Setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public Long getGrantedFrom() { return grantedFrom; }
    public void setGrantedFrom(Long grantedFrom) { this.grantedFrom = grantedFrom; }
    // endregion
}
