package com.salk.aris_backend.usermanagement.internal.api;

import com.salk.aris_backend.usermanagement.internal.entity.*;
import com.salk.aris_backend.usermanagement.api.*;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.service.UserService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class UserLookupServiceImpl implements UserAPI {

    private final UserService userService;

    public UserLookupServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Optional<UserDTO> findById(Long id) {
        return userService.getUserById(id).map(this::toUserDTO);
    }

    @Override
    public Optional<UserDTO> findByEmail(String username) {
        var user = userService.getUserByEmail(username);
        if (user.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(toUserDTO(user.get()));
    }

    private UserDTO toUserDTO(User user) {
        return new UserDTO(
                user.getUserId(),
                user.getFirstname(),
                user.getLastname(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getIsEnabled(),
                user.getLastActive(),
                user.getMustChangePassword(),
                user.getCompletedSignup()
        );
    }

    @Override
    public UserDTO createUser(UserCreationCommand command) {
        User user = new User();
        user.setFirstname(command.firstname());
        user.setLastname(command.lastname());
        user.setEmail(command.email());
        user.setPwdhash(command.pwdhash());
        user.setIsEnabled(command.isEnabled() != null ? command.isEnabled() : true);
        user.setCompletedSignup(false);
        user.setMustChangePassword(command.mustChangePassword() != null ? command.mustChangePassword() : true);
        user.setMagicLinkTokenHash(command.magicLinkTokenHash());
        user.setMagicLinkExpiresAt(command.magicLinkExpiresAt());
        user.setInvitationDeliveryMethod(command.invitationDelivery());
        user.setLastActive(null);
        return toUserDTO(userService.createUser(user));
    }

    @Override
    public Optional<UserSecurityDetailsDTO> getUserSecurityDetailsByEmail(String email) {
        return userService.getUserSecurityDetailsByEmail(email);
    }

    @Override
    public UserDTO setMagicLink(String email, String tokenHash, LocalDateTime expiresAt) {
        return toUserDTO(userService.applyMagicLink(email, tokenHash, expiresAt));
    }

    @Override
    public UserDTO clearMagicLink(String email) {
        return toUserDTO(userService.clearMagicLink(email));
    }

    @Override
    public UserDTO setMustChangePassword(String email, boolean flag) {
        return toUserDTO(userService.setMustChangePassword(email, flag));
    }

    @Override
    public UserDTO setCompletedSignup(String email, boolean flag) {
        return toUserDTO(userService.setCompletedSignup(email, flag));
    }

    @Override
    public boolean validateAndConsumeMagicLink(String email, String plainToken) {
        return userService.validateAndConsumeMagicLink(email, plainToken);
    }

    @Override
    public UserDTO setPassword(String email, String newPwdHash) {
        return toUserDTO(userService.setPassword(email, newPwdHash));
    }

    @Override
    @Transactional
    public void updateLastActive(String email) {
        userService.getUserByEmail(email).ifPresent(userService::updateLastActive);
    }

    // ---- TOTP ----

    @Override
    public UserDTO setTotpSecret(String email, String encryptedSecret) {
        return toUserDTO(userService.setTotpSecret(email, encryptedSecret));
    }

    @Override
    public UserDTO enableTotp(String email, boolean enabled) {
        return toUserDTO(userService.enableTotp(email, enabled));
    }

    @Override
    public Optional<String> getTotpSecret(String email) {
        return userService.getTotpSecret(email);
    }

    // ---- WebAuthn ----

    @Override
    public WebAuthnCredentialDTO registerWebAuthnCredential(Long userId, String credentialId,
                                                             String publicKeyCose, long signCount,
                                                             String deviceName, List<String> transports) {
        return userService.registerWebAuthnCredential(userId, credentialId, publicKeyCose, signCount, deviceName, transports);
    }

    @Override
    public List<WebAuthnCredentialDTO> getWebAuthnCredentials(Long userId) {
        return userService.getWebAuthnCredentials(userId);
    }

    @Override
    public Optional<WebAuthnCredentialDTO> findWebAuthnCredentialById(String credentialId) {
        return userService.findWebAuthnCredentialById(credentialId);
    }

    @Override
    public WebAuthnCredentialDTO updateWebAuthnSignCount(String credentialId, long newSignCount) {
        return userService.updateWebAuthnSignCount(credentialId, newSignCount);
    }

    @Override
    @Transactional
    public void deleteWebAuthnCredential(Long userId, Long credentialDbId) {
        userService.deleteWebAuthnCredential(userId, credentialDbId);
    }

    @Override
    public boolean hasWebAuthnCredentials(Long userId) {
        return userService.hasWebAuthnCredentials(userId);
    }
}
