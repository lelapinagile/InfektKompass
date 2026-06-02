package com.salk.aris_backend.datamanagement.internal.dto.CreateRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EventTypeCreateRequest(
        @NotBlank(message = "Event type name is required") @Size(max = 100, message = "Event type name must not exceed 100 characters")
        String name,

        @Size(max = 2000, message = "Comment must not exceed 2000 characters")
        String comment
) {}
