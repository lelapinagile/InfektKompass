package com.salk.aris_backend.authentication.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Binds the {@code mfa.*} configuration properties.
 */
@Component
@ConfigurationProperties(prefix = "mfa")
public class MfaProperties {

    /** When true every user must enroll at least one second factor before accessing the app. */
    private boolean required = false;

    private Totp totp = new Totp();
    private WebAuthn webauthn = new WebAuthn();

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }

    public Totp getTotp() { return totp; }
    public void setTotp(Totp totp) { this.totp = totp; }

    public WebAuthn getWebauthn() { return webauthn; }
    public void setWebauthn(WebAuthn webauthn) { this.webauthn = webauthn; }

    public static class Totp {
        private String issuer = "ARIS";
        /** 32-byte AES key, Base64-encoded. */
        private String encryptionKey;

        public String getIssuer() { return issuer; }
        public void setIssuer(String issuer) { this.issuer = issuer; }

        public String getEncryptionKey() { return encryptionKey; }
        public void setEncryptionKey(String encryptionKey) { this.encryptionKey = encryptionKey; }
    }

    public static class WebAuthn {
        private String rpId = "localhost";
        private String rpName = "ARIS";
        private java.util.List<String> allowedOrigins = new java.util.ArrayList<>();

        public String getRpId() { return rpId; }
        public void setRpId(String rpId) { this.rpId = rpId; }

        public String getRpName() { return rpName; }
        public void setRpName(String rpName) { this.rpName = rpName; }

        public java.util.List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(java.util.List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }
}

