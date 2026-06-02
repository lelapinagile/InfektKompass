package com.salk.aris_backend.authentication.internal.API;

import com.salk.aris_backend.authentication.api.AuthAPI;
import com.salk.aris_backend.authentication.internal.service.AuthenticationService;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthAPI {

    private final AuthenticationService authService;

    public AuthServiceImpl(AuthenticationService authService){
        this.authService = authService;
    }

    @Override
    public void invalidateUserSession(String email) {
        authService.invalidateUserSession(email);
    }

    @Override
    public void refreshUserSession(String email) {
        authService.refreshUserSession(email);
    }
}
