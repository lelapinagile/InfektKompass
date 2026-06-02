package com.salk.aris_backend.usermanagement.internal.entity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.salk.aris_backend.usermanagement.api.InvitationDelivery;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.time.LocalDateTime;
import java.util.List;

@Audited

@Entity
@Table(name = "users",schema = "user_management")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class User {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "firstname",nullable = false,length = 50)
    @NotNull
    @Size(max = 50)
    private String firstname;

    @Column(name = "lastname",nullable = false,length = 100)
    @NotNull
    @Size(max = 100)
    private String lastname;

    @Column(name = "email", nullable = false, length = 250, unique = true)
    @NotNull
    @Size(max = 250)
    @Email(message = "Please provide a valid email adress")
    private String email;

    @JsonIgnore
    @Column(name = "pwdhash",nullable = false,length = 68)
    @NotNull
    @Size(max = 68)
    private String pwdhash;
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "invitation_delivery_method", length = 10, updatable = false)
    private InvitationDelivery invitationDeliveryMethod;

    @Column(name = "is_enabled", nullable = false)
    @NotNull
    private Boolean isEnabled;

    @NotAudited
    @Column(name = "last_active")
    private LocalDateTime lastActive;

    @Column(name = "completed_signup", nullable = false)
    @NotNull
    private Boolean completedSignup = false;

    @JsonIgnore
    @Column(name = "magic_link_token_hash", length = 100)
    @Size(max = 100)
    private String magicLinkTokenHash;

    @JsonIgnore
    @Column(name = "magic_link_expires_at")
    private LocalDateTime magicLinkExpiresAt;

    @Column(name = "must_change_password", nullable = false)
    @NotNull
    private Boolean mustChangePassword = false;

    @NotAudited
    @Column(name = "totp_secret_encrypted", length = 512)
    private String totpSecretEncrypted;

    @Column(name = "totp_enabled", nullable = false)
    private Boolean totpEnabled = false;

    @Column(name = "is_root_admin", nullable = false)
    private Boolean isRootAdmin = false;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @NotAudited
    private List<UserDepartment> memberships;

    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @NotAudited
    private List<UserRole> userRoles;

    //region Setter/Getter
    public List<UserRole> getUserRoles() { return userRoles; }
    public void setUserRoles(List<UserRole> userRoles) { this.userRoles = userRoles; }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
        public String getFirstname() {
        return firstname;
    }

    public void setFirstname(String firstname) {
        this.firstname = firstname;
    }

    public String getLastname() {
        return lastname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPwdhash() {
        return pwdhash;
    }

    public void setPwdhash(String pwdhash) {
        this.pwdhash = pwdhash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getIsEnabled() {
        return isEnabled;
    }

    public void setIsEnabled(Boolean enabled) {
        isEnabled = enabled;
    }

    public LocalDateTime getLastActive() {
        return lastActive;
    }

    public void setLastActive(LocalDateTime lastActive) {
        this.lastActive = lastActive;
    }
    public Boolean getCompletedSignup() {
        return completedSignup;
    }

    public void setCompletedSignup(Boolean completedSignup) {
        this.completedSignup = completedSignup;
    }

    @JsonIgnore
    public String getVerificationCode() {
        return magicLinkTokenHash;
    }

    public void setVerificationCode(String verificationCode) {
        this.magicLinkTokenHash = verificationCode;
    }

    @JsonIgnore
    public LocalDateTime getVerificationCodeTime() {
        return magicLinkExpiresAt;
    }

    public void setVerificationCodeTime(LocalDateTime verificationCodeTime) {
        this.magicLinkExpiresAt = verificationCodeTime;
    }

    @JsonIgnore
    public String getMagicLinkTokenHash() {
        return magicLinkTokenHash;
    }

    public void setMagicLinkTokenHash(String magicLinkTokenHash) {
        this.magicLinkTokenHash = magicLinkTokenHash;
    }

    @JsonIgnore
    public LocalDateTime getMagicLinkExpiresAt() {
        return magicLinkExpiresAt;
    }

    public void setMagicLinkExpiresAt(LocalDateTime magicLinkExpiresAt) {
        this.magicLinkExpiresAt = magicLinkExpiresAt;
    }

    public Boolean getMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(Boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    public String getTotpSecretEncrypted() {
        return totpSecretEncrypted;
    }

    public void setTotpSecretEncrypted(String totpSecretEncrypted) {
        this.totpSecretEncrypted = totpSecretEncrypted;
    }

    public Boolean getTotpEnabled() {
        return totpEnabled != null && totpEnabled;
    }

    public void setTotpEnabled(Boolean totpEnabled) {
        this.totpEnabled = totpEnabled;
    }

    public Boolean getIsRootAdmin() {
        return isRootAdmin != null && isRootAdmin;
    }

    public void setIsRootAdmin(Boolean isRootAdmin) {
        this.isRootAdmin = isRootAdmin;
    }

    public InvitationDelivery getInvitationDeliveryMethod() {
        return invitationDeliveryMethod;
    }

    public void setInvitationDeliveryMethod(InvitationDelivery invitationDeliveryMethod) {
        this.invitationDeliveryMethod = invitationDeliveryMethod;
    }

    //endregion
}


