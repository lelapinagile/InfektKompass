package com.salk.aris_backend.usermanagement.api;

import java.time.LocalDateTime;

public record UserResponse(
        Long userId,
        String firstname,
        String lastname,
        String email,
        LocalDateTime createdAt,
        Boolean isEnabled,
        LocalDateTime lastActive,
        Boolean mustChangePassword,
        Boolean completedSignup
) {}


