package com.salk.aris_backend.authentication.internal.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequestDTO (

    @NotBlank(message = "Firstname is required")
    String firstName,

    @NotBlank(message = "Lastname is required")
    String lastName,

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email,

    @NotBlank(message = "Password is required")
    String password
){}