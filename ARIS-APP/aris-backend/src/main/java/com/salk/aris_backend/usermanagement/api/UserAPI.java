package com.salk.aris_backend.usermanagement.api;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserAPI {
    Optional<UserDTO> findByEmail(String email);
    Optional<UserDTO> findById(Long id);
    UserDTO createUser(UserCreationCommand command);
    Optional<UserSecurityDetailsDTO> getUserSecurityDetailsByEmail(String email);

    void updateLastActive(String email);

    UserDTO setMagicLink(String email, String tokenHash, LocalDateTime expiresAt);
    UserDTO clearMagicLink(String email);
    UserDTO setMustChangePassword(String email, boolean flag);
    UserDTO setCompletedSignup(String email, boolean flag);
    boolean validateAndConsumeMagicLink(String email, String plainToken);
    UserDTO setPassword(String email, String newPwdHash);

    // TOTP
    UserDTO setTotpSecret(String email, String encryptedSecret);
    UserDTO enableTotp(String email, boolean enabled);
    Optional<String> getTotpSecret(String email);

    // WebAuthn
    WebAuthnCredentialDTO registerWebAuthnCredential(Long userId, String credentialId,
                                                     String publicKeyCose, long signCount,
                                                     String deviceName, List<String> transports);
    List<WebAuthnCredentialDTO> getWebAuthnCredentials(Long userId);
    Optional<WebAuthnCredentialDTO> findWebAuthnCredentialById(String credentialId);
    WebAuthnCredentialDTO updateWebAuthnSignCount(String credentialId, long newSignCount);
    void deleteWebAuthnCredential(Long userId, Long credentialDbId);
    boolean hasWebAuthnCredentials(Long userId);
}

