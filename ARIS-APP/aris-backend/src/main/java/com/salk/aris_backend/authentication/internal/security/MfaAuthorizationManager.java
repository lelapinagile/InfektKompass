package com.salk.aris_backend.authentication.internal.security;

import com.salk.aris_backend.authentication.internal.config.MfaProperties;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.authentication.RememberMeAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Authorization manager for endpoints that require a completed second factor
 * when {@code mfa.required=true}.
 *
 * <p>Decision logic:
 * <ul>
 *   <li>If the request is not authenticated → deny.</li>
 *   <li>If {@code mfa.required=false} → allow (password factor alone is sufficient).</li>
 *   <li>If {@code mfa.required=true} → allow only when the authentication contains
 *       {@value MfaFactors#TOTP} or {@value MfaFactors#WEBAUTHN} in its authority list.</li>
 * </ul>
 *
 * <p>Endpoints under {@code /api/auth/mfa/**} intentionally bypass this manager
 * (they only require {@code authenticated()}) so users can complete or set up their
 * second factor even before they have the second-factor authority.
 */
@Component
public class MfaAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final MfaProperties mfaProperties;

    public MfaAuthorizationManager(MfaProperties mfaProperties) {
        this.mfaProperties = mfaProperties;
    }

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authenticationSupplier,
                                         RequestAuthorizationContext context) {
        Authentication auth = authenticationSupplier.get();

        if (auth == null || !auth.isAuthenticated()) {
            return new AuthorizationDecision(false);
        }

        if (!mfaProperties.isRequired()) {
            return new AuthorizationDecision(true);
        }

        // Remember-me tokens are only issued after full authentication (password + MFA),
        // so a RememberMeAuthenticationToken implicitly satisfies the MFA requirement.
        if (auth instanceof RememberMeAuthenticationToken) {
            return new AuthorizationDecision(true);
        }

        boolean hasSecondFactor = auth.getAuthorities().stream()
                .anyMatch(a -> MfaFactors.TOTP.equals(a.getAuthority())
                            || MfaFactors.WEBAUTHN.equals(a.getAuthority()));

        return new AuthorizationDecision(hasSecondFactor);
    }
}
