package com.salk.aris_backend.usermanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminCreateUserRequestDTO(
        @NotBlank(message = "Firstname is required")
        @Size(max = 50)
        String firstname,

        @NotBlank(message = "Lastname is required")
        @Size(max = 100)
        String lastname,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 250)
        String email
) {}

