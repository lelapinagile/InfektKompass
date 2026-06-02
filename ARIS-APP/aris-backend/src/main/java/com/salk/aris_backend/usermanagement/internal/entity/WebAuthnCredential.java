package com.salk.aris_backend.usermanagement.internal.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Stores a WebAuthn public-key credential (passkey) linked to a user.
 * credentialId is the raw bytes from the authenticator, stored Base64url-encoded.
 */
@Entity
@Table(name = "webauthn_credentials", schema = "user_management")
public class WebAuthnCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Base64url-encoded credential ID supplied by the authenticator. */
    @NotNull
    @Size(max = 1024)
    @Column(name = "credential_id", nullable = false, unique = true, length = 1024)
    private String credentialId;

    /** COSE-encoded public key, Base64url-encoded. */
    @NotNull
    @Column(name = "public_key_cose", nullable = false, columnDefinition = "TEXT")
    private String publicKeyCose;

    /** Monotonically increasing signature counter (replay-attack prevention). */
    @NotNull
    @Column(name = "sign_count", nullable = false)
    private Long signCount = 0L;

    /** Device/authenticator label chosen by the user. */
    @Size(max = 200)
    @Column(name = "device_name", length = 200)
    private String deviceName;

    // Transports reported by authenticator (e.g. "hybrid,internal") for allowCredentials
    @Column(name = "transports", length = 200)
    private String transports;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ---------------------------------------------------------------- Getters / Setters

    public Long getId() { return id; }

    public String getCredentialId() { return credentialId; }
    public void setCredentialId(String credentialId) { this.credentialId = credentialId; }

    public String getPublicKeyCose() { return publicKeyCose; }
    public void setPublicKeyCose(String publicKeyCose) { this.publicKeyCose = publicKeyCose; }

    public Long getSignCount() { return signCount; }
    public void setSignCount(Long signCount) { this.signCount = signCount; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public String getTransports() { return transports; }
    public void setTransports(String transports) { this.transports = transports; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}

