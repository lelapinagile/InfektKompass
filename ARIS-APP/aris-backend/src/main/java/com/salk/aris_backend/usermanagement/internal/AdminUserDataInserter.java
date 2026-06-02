package com.salk.aris_backend.usermanagement.internal;

import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstraps the root admin user defined in application.yaml (admin.bootstrap.*).
 * The root admin has isRootAdmin=true which grants implicit access to all authorities.
 * No role is assigned — role-based permissions are irrelevant for the root admin.
 * Runs after PermissionDataInserter (@Order 1).
 */
@Order(2)
@Component
public class AdminUserDataInserter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserDataInserter.class);

    @Value("${admin.bootstrap.email}")
    private String adminEmail;

    @Value("${admin.bootstrap.firstname}")
    private String adminFirstname;

    @Value("${admin.bootstrap.lastname}")
    private String adminLastname;

    @Value("${admin.bootstrap.password}")
    private String adminPassword;

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    public AdminUserDataInserter(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String email = adminEmail.toLowerCase();

        userService.getUserByEmail(email).ifPresentOrElse(
                existing -> {
                    if (!Boolean.TRUE.equals(existing.getIsRootAdmin())) {
                        existing.setIsRootAdmin(true);
                        userService.updateUser(existing);
                        log.info("Existing user {} promoted to root admin", email);
                    } else {
                        log.info("Root admin already exists: {}", email);
                    }
                },
                () -> {
                    User root = new User();
                    root.setFirstname(adminFirstname);
                    root.setLastname(adminLastname);
                    root.setEmail(email);
                    root.setPwdhash(passwordEncoder.encode(adminPassword));
                    root.setIsEnabled(true);
                    root.setCompletedSignup(true);
                    root.setMustChangePassword(false);
                    root.setIsRootAdmin(true);
                    root.setMagicLinkTokenHash(null);
                    root.setMagicLinkExpiresAt(null);
                    userService.createUser(root);
                    log.info("Root admin created: {}", email);
                }
        );
    }
}
