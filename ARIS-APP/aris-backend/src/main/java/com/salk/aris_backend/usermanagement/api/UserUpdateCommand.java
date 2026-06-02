package com.salk.aris_backend.usermanagement.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserUpdateCommand(
        @NotNull(message = "User ID is required for update")
        Long userId,

        @NotBlank(message = "First name is required")
        @Size(max = 50, message = "First name must not exceed 50 characters")
        String firstname,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastname,

        @Email(message = "Invalid email format")
        @Size(max = 250, message = "Email must not exceed 250 characters")
        String email,

        Boolean isEnabled
) {}
