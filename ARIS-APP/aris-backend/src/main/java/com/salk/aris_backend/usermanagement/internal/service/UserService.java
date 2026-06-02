package com.salk.aris_backend.usermanagement.internal.service;

import com.salk.aris_backend.common.InvalidateUserSessionEvent;
import com.salk.aris_backend.common.RefreshUserSessionEvent;
import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.usermanagement.api.*;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.entity.RolePermission;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import com.salk.aris_backend.usermanagement.internal.entity.WebAuthnCredential;
import com.salk.aris_backend.usermanagement.internal.mapper.UserMapper;
import com.salk.aris_backend.usermanagement.internal.repository.UserRepository;
import com.salk.aris_backend.usermanagement.internal.repository.WebAuthnCredentialRepository;
import com.salk.aris_backend.usermanagement.internal.specification.UserSpecification;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final WebAuthnCredentialRepository webAuthnCredentialRepository;
    private final UserRoleService userRoleService;
    private final ApplicationEventPublisher eventPublisher;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepository,
                       WebAuthnCredentialRepository webAuthnCredentialRepository,
                       @Lazy UserRoleService userRoleService,
                       ApplicationEventPublisher eventPublisher,
                       UserMapper userMapper,
                       @Lazy PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.webAuthnCredentialRepository = webAuthnCredentialRepository;
        this.userRoleService = userRoleService;
        this.eventPublisher = eventPublisher;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------------- SEARCH & PAGINATION ----------------

    private Page<User> getPage(UserPageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "lastname");
        List<Specification<User>> specs = new ArrayList<>();

        // Always exclude root admin from all list/search results
        specs.add(UserSpecification.isNotRootAdmin());

        if (request.getFirstname() != null && !request.getFirstname().isEmpty()) {
            specs.add(UserSpecification.hasFirstname(request.getFirstname()));
        }
        if (request.getLastname() != null && !request.getLastname().isEmpty()) {
            specs.add(UserSpecification.hasLastname(request.getLastname()));
        }
        if (request.getEmail() != null && !request.getEmail().isEmpty()) {
            specs.add(UserSpecification.hasEmail(request.getEmail()));
        }
        if (request.getRoleId() != null) {
            specs.add(UserSpecification.hasRole(request.getRoleId()));
        }
        if (request.getPermissionId() != null) {
            specs.add(UserSpecification.hasPermission(request.getPermissionId()));
        }

        Specification<User> spec = PaginationUtils.combineSpecifications(specs, request);
        return userRepository.findAll(spec, pageable);
    }

    public List<UserResponse> getPagedList(UserPageRequest request) {
        return getPage(request).getContent().stream()
                .map(userMapper::toResponse).toList();
    }

    public Page<UserResponse> getPageForController(UserPageRequest request) {
        return getPage(request).map(userMapper::toResponse);
    }

    public int getPageCount(UserPageRequest request) {
        return getPage(request).getTotalPages();
    }

    // ---------------- CRUD ----------------

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public List<User> getAllUsers() {
        return userRepository.findAllByIsRootAdminFalse();
    }

    @Transactional
    public User createUser(User user) {
        return userRepository.save(user);
    }

    @Transactional
    public User updateUserInfo(Long id, UserUpdateInfoCommand dto, Long requestingUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + id));
        denyIfRootAdminModifiedByOther(user, requestingUserId);

        user.setFirstname(dto.firstname());
        user.setLastname(dto.lastname());
        User saved = userRepository.save(user);
        eventPublisher.publishEvent(new RefreshUserSessionEvent(saved.getEmail()));
        return saved;
    }

    @Transactional
    public User updateUserEmail(Long id, UserUpdateEmailCommand dto, Long requestingUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + id));
        denyIfRootAdminModifiedByOther(user, requestingUserId);

        String oldEmail = user.getEmail();
        user.setEmail(dto.email());
        User saved = userRepository.save(user);
        revokeUserSessions(oldEmail);
        eventPublisher.publishEvent(new RefreshUserSessionEvent(saved.getEmail()));
        return saved;
    }

    @Transactional
    public User updateUserStatus(Long id, UserUpdateStatusCommand dto, Long requestingUserId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + id));
        denyIfRootAdminModifiedByOther(user, requestingUserId);

        user.setIsEnabled(dto.isEnabled());
        User saved = userRepository.save(user);
        if (!dto.isEnabled()) {
            revokeUserSessions(saved.getEmail());
        } else {
            eventPublisher.publishEvent(new RefreshUserSessionEvent(saved.getEmail()));
        }
        return saved;
    }


    public User updateUser(User user) {
        User saved = userRepository.save(user);
        eventPublisher.publishEvent(new RefreshUserSessionEvent(saved.getEmail()));
        return saved;
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.findById(id).ifPresent(user -> {
            if (Boolean.TRUE.equals(user.getIsRootAdmin())) {
                throw new AccessDeniedException("Root admin account cannot be deleted");
            }
            String email = user.getEmail();
            userRepository.deleteById(id);
            revokeUserSessions(email);
        });
    }

    @Transactional
    public void updateLastActive(User user) {
        userRepository.updateLastActiveById(user.getUserId(), LocalDateTime.now());
    }

    // ---------------- ROOT ADMIN GUARD ----------------

    private void denyIfRootAdminModifiedByOther(User target, Long requestingUserId) {
        if (Boolean.TRUE.equals(target.getIsRootAdmin()) && !target.getUserId().equals(requestingUserId)) {
            throw new AccessDeniedException("Root admin account cannot be modified by other users");
        }
    }

    // ---------------- ROLES & PERMISSIONS ----------------

    public List<UserRole> getUserRoles(Long userId) {
        return userRoleService.getRolesByUser(userId);
    }

    public Set<Permission> getUserPermissions(Long userId) {
        return userRoleService.getRolesByUser(userId).stream()
                .flatMap(ur -> ur.getRole().getRolePermissions().stream())
                .map(RolePermission::getPermission)
                .collect(Collectors.toSet());
    }

    public Optional<UserSecurityDetailsDTO> getUserSecurityDetailsByEmail(String email) {
        return userRepository.findByEmail(email).map(user -> {
            Set<String> permissions = userRoleService.getUserPermissionNames(user.getUserId());
            boolean webAuthnEnabled = webAuthnCredentialRepository.findAllByUser_UserId(user.getUserId()).size() > 0;
            return new UserSecurityDetailsDTO(
                    user.getUserId(),
                    user.getEmail(),
                    user.getPwdhash(),
                    user.getIsEnabled(),
                    user.getMustChangePassword(),
                    user.getTotpEnabled(),
                    webAuthnEnabled,
                    user.getIsRootAdmin(),
                    permissions
            );
        });
    }

    // ---------------- MAGIC LINK ----------------

    @Transactional
    public User applyMagicLink(String email, String tokenHash, LocalDateTime expiresAt) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setMagicLinkTokenHash(tokenHash);
        user.setMagicLinkExpiresAt(expiresAt);
        user.setMustChangePassword(true);
        return userRepository.save(user);
    }

    @Transactional
    public User clearMagicLink(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setMagicLinkTokenHash(null);
        user.setMagicLinkExpiresAt(null);
        return userRepository.save(user);
    }

    @Transactional
    public User setMustChangePassword(String email, boolean flag) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setMustChangePassword(flag);
        return userRepository.save(user);
    }

    @Transactional
    public User setCompletedSignup(String email, boolean flag) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setCompletedSignup(flag);
        return userRepository.save(user);
    }

    @Transactional
    public boolean validateAndConsumeMagicLink(String email, String plainToken) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));

        if (user.getMagicLinkTokenHash() == null || user.getMagicLinkExpiresAt() == null) {
            return false;
        }
        if (LocalDateTime.now().isAfter(user.getMagicLinkExpiresAt())) {
            return false;
        }
        if (!passwordEncoder.matches(plainToken, user.getMagicLinkTokenHash())) {
            return false;
        }

        user.setMagicLinkTokenHash(null);
        user.setMagicLinkExpiresAt(null);
        userRepository.save(user);
        return true;
    }

    @Transactional
    public User setPassword(String email, String newPwdHash) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setPwdhash(newPwdHash);
        return userRepository.save(user);
    }

    public void revokeUserSessions(String email) {
        eventPublisher.publishEvent(new InvalidateUserSessionEvent(email));
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found!"));
    }

    // ---------------- TOTP ----------------

    @Transactional
    public User setTotpSecret(String email, String encryptedSecret) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setTotpSecretEncrypted(encryptedSecret);
        return userRepository.save(user);
    }

    @Transactional
    public User enableTotp(String email, boolean enabled) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found!"));
        user.setTotpEnabled(enabled);
        if (!enabled) {
            user.setTotpSecretEncrypted(null);
        }
        return userRepository.save(user);
    }

    public Optional<String> getTotpSecret(String email) {
        return userRepository.findByEmail(email).map(User::getTotpSecretEncrypted);
    }

    // ---------------- WEBAUTHN ----------------

    private WebAuthnCredentialDTO toWebAuthnCredentialDTO(WebAuthnCredential c) {
        List<String> transports = (c.getTransports() != null && !c.getTransports().isBlank())
                ? List.of(c.getTransports().split(","))
                : List.of();
        return new WebAuthnCredentialDTO(
                c.getId(),
                c.getCredentialId(),
                c.getPublicKeyCose(),
                c.getSignCount(),
                c.getDeviceName(),
                c.getCreatedAt(),
                c.getUser().getUserId(),
                transports
        );
    }

    @Transactional
    public WebAuthnCredentialDTO registerWebAuthnCredential(Long userId, String credentialId,
                                                             String publicKeyCose, long signCount,
                                                             String deviceName, List<String> transports) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found!"));
        WebAuthnCredential cred = new WebAuthnCredential();
        cred.setUser(user);
        cred.setCredentialId(credentialId);
        cred.setPublicKeyCose(publicKeyCose);
        cred.setSignCount(signCount);
        cred.setDeviceName(deviceName);
        if (transports != null && !transports.isEmpty()) {
            cred.setTransports(String.join(",", transports));
        }
        return toWebAuthnCredentialDTO(webAuthnCredentialRepository.save(cred));
    }

    public List<WebAuthnCredentialDTO> getWebAuthnCredentials(Long userId) {
        return webAuthnCredentialRepository.findAllByUser_UserId(userId)
                .stream().map(this::toWebAuthnCredentialDTO).toList();
    }

    public Optional<WebAuthnCredentialDTO> findWebAuthnCredentialById(String credentialId) {
        return webAuthnCredentialRepository.findByCredentialId(credentialId)
                .map(this::toWebAuthnCredentialDTO);
    }

    @Transactional
    public WebAuthnCredentialDTO updateWebAuthnSignCount(String credentialId, long newSignCount) {
        WebAuthnCredential cred = webAuthnCredentialRepository.findByCredentialId(credentialId)
                .orElseThrow(() -> new EntityNotFoundException("Credential not found: " + credentialId));
        cred.setSignCount(newSignCount);
        return toWebAuthnCredentialDTO(webAuthnCredentialRepository.save(cred));
    }

    @Transactional
    public void deleteWebAuthnCredential(Long userId, Long credentialDbId) {
        WebAuthnCredential cred = webAuthnCredentialRepository.findById(credentialDbId)
                .orElseThrow(() -> new EntityNotFoundException("Credential not found: " + credentialDbId));
        if (!cred.getUser().getUserId().equals(userId)) {
            throw new SecurityException("Credential does not belong to user");
        }
        webAuthnCredentialRepository.delete(cred);
    }

    public boolean hasWebAuthnCredentials(Long userId) {
        return !webAuthnCredentialRepository.findAllByUser_UserId(userId).isEmpty();
    }
}
