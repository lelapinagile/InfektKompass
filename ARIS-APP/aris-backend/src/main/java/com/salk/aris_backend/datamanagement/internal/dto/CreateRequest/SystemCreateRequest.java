package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SystemCreateRequest(
        @NotBlank(message = "System name is required") @Size(max = 100, message = "System name must not exceed 100 characters")
        String name,

        @Size(max = 5000, message = "Comment must not exceed 5000 characters")
        String comment
) {}
