package com.salk.aris_backend.authentication.internal.DTO;

public record UserDetailResponseDTO (
        String firstName,
        String lastName,
        String email,
        boolean mfaVerified
)
{}
