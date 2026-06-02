package com.salk.aris_backend.authentication.internal.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record MagicLoginRequestDTO(
        @NotBlank(message = "Token is required")
        String token,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email
) {}

