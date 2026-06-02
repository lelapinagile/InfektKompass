package com.salk.aris_backend.usermanagement.api;

import jakarta.validation.constraints.NotNull;

public record UserUpdateStatusCommand(
        @NotNull(message = "isEnabled is required")
        Boolean isEnabled
) {}
