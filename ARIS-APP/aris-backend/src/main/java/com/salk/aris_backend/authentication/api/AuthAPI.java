package com.salk.aris_backend.authentication.api;

import org.springframework.modulith.NamedInterface;

@NamedInterface("auth")
public interface AuthAPI {
    void invalidateUserSession(String email);
    void refreshUserSession(String email);
}
