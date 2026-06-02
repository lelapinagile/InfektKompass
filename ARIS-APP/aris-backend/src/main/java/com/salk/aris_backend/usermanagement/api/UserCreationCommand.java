package com.salk.aris_backend.usermanagement.api;

import java.time.LocalDateTime;

public record UserCreationCommand(
        String firstname,
        String lastname,
        String email,
        String pwdhash,
        Boolean isEnabled,
        Boolean mustChangePassword,
        String magicLinkTokenHash,
        LocalDateTime magicLinkExpiresAt,
        InvitationDelivery invitationDelivery
) {}