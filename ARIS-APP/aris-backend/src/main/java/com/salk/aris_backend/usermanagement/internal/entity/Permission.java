package com.salk.aris_backend.usermanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.Audited;

import java.util.Set;

@Audited

@Entity
@Table(name = "Permission", schema = "user_management")
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "permission_id")
    private Long permissionId;

    @Column(name = "name",nullable = false,length = 50)
    @NotNull
    @Size(max = 50)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    @Size(max = 2000)
    private String description;

    @OneToMany(mappedBy = "permission")
    @JsonIgnore
    @org.hibernate.envers.NotAudited
    private Set<RolePermission> rolePermissions;

    //Setter Getter

    public Long getPermissionId() {
        return permissionId;
    }

    public void setPermissionId(Long permissionId) {
        this.permissionId = permissionId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
    public Set<RolePermission> getRolePermissions() { return rolePermissions; }
    public void setRolePermissions(Set<RolePermission> rolePermissions) { this.rolePermissions = rolePermissions; }

}

