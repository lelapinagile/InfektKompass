package com.salk.aris_backend.usermanagement.internal.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.envers.Audited;
import java.time.LocalDateTime;

@Audited
@Entity
@Table(name = "user_roles", schema = "user_management")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class UserRole {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "granted_from")
    private Long grantedFrom;

    @Column(name = "granted_at", nullable = false)
    @NotNull
    private LocalDateTime grantedAt = LocalDateTime.now();

    public UserRole() {}

    public UserRole(User user, Role role, Long grantedFrom, LocalDateTime grantedAt) {
        this.user = user;
        this.role = role;
        this.grantedFrom = grantedFrom;
        this.grantedAt = grantedAt;
    }

    //region Getters/Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Long getGrantedFrom() { return grantedFrom; }
    public void setGrantedFrom(Long grantedFrom) { this.grantedFrom = grantedFrom; }

    public LocalDateTime getGrantedAt() { return grantedAt; }
    public void setGrantedAt(LocalDateTime grantedAt) { this.grantedAt = grantedAt; }
    //endregion
}

