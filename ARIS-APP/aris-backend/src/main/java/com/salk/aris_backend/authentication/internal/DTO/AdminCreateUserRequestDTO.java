package com.salk.aris_backend.authentication.internal.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminCreateUserRequestDTO(
        @NotBlank(message = "First name is required")
        @Size(max = 50, message = "First name must not exceed 50 characters")
        String firstname,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastname,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 250, message = "Email must not exceed 250 characters")
        String email
) {}

