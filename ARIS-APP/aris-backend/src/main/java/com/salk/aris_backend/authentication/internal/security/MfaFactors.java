package com.salk.aris_backend.authentication.internal.security;

import org.springframework.security.core.GrantedAuthority;

/**
 * Authority string constants for custom MFA second factors.
 *
 * Spring Security 7 automatically adds its own FactorGrantedAuthority for
 * the password factor (FACTOR_PASSWORD) when DaoAuthenticationProvider
 * authenticates a user. These constants cover the second-factor authorities
 * that our code adds after TOTP or WebAuthn verification succeeds.
 */
public final class MfaFactors {

    public static final String TOTP     = "FACTOR_TOTP";
    public static final String WEBAUTHN = "FACTOR_WEBAUTHN";

    private MfaFactors() {}

    public static GrantedAuthority totpAuthority()    { return () -> TOTP; }
    public static GrantedAuthority webAuthnAuthority() { return () -> WEBAUTHN; }
}
