package com.salk.aris_backend.usermanagement.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateEmailCommand(
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 250, message = "Email must not exceed 250 characters")
        String email
) {}
