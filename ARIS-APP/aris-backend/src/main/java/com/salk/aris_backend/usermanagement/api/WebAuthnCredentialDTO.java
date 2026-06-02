package com.salk.aris_backend.usermanagement.api;

import java.time.LocalDateTime;
import java.util.List;

public record WebAuthnCredentialDTO(
        Long id,
        String credentialId,
        String publicKeyCose,
        long signCount,
        String deviceName,
        LocalDateTime createdAt,
        Long userId,
        List<String> transports
) {}
