package com.salk.aris_backend.authentication.internal.API;

import com.salk.aris_backend.common.InvalidateUserSessionEvent;
import com.salk.aris_backend.common.RefreshUserSessionEvent;
import com.salk.aris_backend.authentication.internal.service.AuthenticationService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SessionEventListener {

    private final AuthenticationService authService;

    public SessionEventListener(AuthenticationService authService) {
        this.authService = authService;
    }

    @EventListener
    public void onInvalidateSession(InvalidateUserSessionEvent event) {
        authService.invalidateUserSession(event.email());
    }

    @EventListener
    public void onRefreshSession(RefreshUserSessionEvent event) {
        authService.refreshUserSession(event.email());
    }
}


