package com.salk.aris_backend.email.api;

import jakarta.validation.constraints.Email;
import org.springframework.modulith.NamedInterface;

@NamedInterface("email")
public interface EmailAPI {
    void sendMagicLinkEmail(@Email String to, String magicLinkUrl, String firstName, String lastName, boolean isReset);
}
