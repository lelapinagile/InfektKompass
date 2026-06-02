package com.salk.aris_backend.authentication.internal.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Blocks all authenticated requests (except the allow-listed paths below) when
 * the user's {@code mustChangePassword} flag is {@code true}.
 *
 * <p>Returns HTTP 403 with {@code {"error": "PASSWORD_CHANGE_REQUIRED"}}.
 *
 * <p>MFA-pending state is no longer tracked here. Spring Security 7's
 * {@code FactorGrantedAuthority} model handles second-factor requirements at
 * the authorization layer via {@link MfaAuthorizationManager}.
 */
public class MustChangePasswordFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_PATHS = Set.of(
            "/api/auth/change-password",
            "/api/auth/logout",
            "/api/auth/csrf",
            "/api/auth/me"
    );

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.isAuthenticated()
                && auth.getPrincipal() instanceof AuthenticationUserDetails userDetails) {

            boolean mustChange = Boolean.TRUE.equals(
                    userDetails.getUserSecurityDetails().mustChangePassword());

            if (mustChange && !isAllowedPath(request.getRequestURI())) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                objectMapper.writeValue(response.getWriter(),
                        Map.of("error", "PASSWORD_CHANGE_REQUIRED"));
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAllowedPath(String uri) {
        return ALLOWED_PATHS.stream().anyMatch(uri::startsWith);
    }
}
