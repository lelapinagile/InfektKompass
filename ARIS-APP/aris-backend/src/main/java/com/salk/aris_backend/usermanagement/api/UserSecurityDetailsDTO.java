package com.salk.aris_backend.usermanagement.api;

import java.util.Set;

public record UserSecurityDetailsDTO(
        Long userId,
        String email,
        String pwdhash,
        Boolean isEnabled,
        Boolean mustChangePassword,
        Boolean totpEnabled,
        Boolean webAuthnEnabled,
        Boolean isRootAdmin,
        Set<String> permissions
) {}
