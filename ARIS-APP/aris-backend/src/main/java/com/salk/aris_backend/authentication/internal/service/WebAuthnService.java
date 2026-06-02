package com.salk.aris_backend.authentication.internal.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.salk.aris_backend.authentication.internal.config.MfaProperties;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import com.salk.aris_backend.usermanagement.api.WebAuthnCredentialDTO;
import com.webauthn4j.WebAuthnManager;
import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.data.*;
import com.webauthn4j.data.attestation.authenticator.*;
import com.webauthn4j.data.attestation.statement.AttestationStatement;
import com.webauthn4j.data.attestation.statement.NoneAttestationStatement;
import com.webauthn4j.authenticator.*;
import com.webauthn4j.credential.*;
import com.webauthn4j.data.client.Origin;
import com.webauthn4j.data.client.challenge.DefaultChallenge;
import com.webauthn4j.server.ServerProperty;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;

/**
 * WebAuthnService verwaltet WebAuthn (FIDO2) Registrierung und Authentifizierung.
 * <p>
 * Implementiert FIDO2 Attestation/Assertion-Verifizierung mittels {@code webauthn4j}.
 * Integriert mit Spring Security und persisiert Credentials in der eigenen Tabelle.
 */
@Service
public class WebAuthnService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int CHALLENGE_BYTES = 32;
    private static final Set<String> ALLOWED_TRANSPORTS = Set.of("usb", "nfc", "ble", "internal", "hybrid");

    private final UserAPI userAPI;
    private final MfaProperties mfaProperties;
    private final ObjectConverter objectConverter = new ObjectConverter();
    // Removed direct Mapper fields to force usage of converter wrappers
    private final WebAuthnManager webAuthnManager;

    public WebAuthnService(UserAPI userAPI, MfaProperties mfaProperties) {
        this.userAPI = userAPI;
        this.mfaProperties = mfaProperties;
        // In Produktion: TrustAnchor-Konfiguration hier laden.
        // Für Diplomarbeit/Eigenbetrieb ohne MDS: createNonStrictWebAuthnManager() reicht aus.
        this.webAuthnManager = WebAuthnManager.createNonStrictWebAuthnManager();
    }

    // ---------------------------------------------------------------- Challenge

    /**
     * Generiert eine kryptographisch zufällige Challenge für WebAuthn.
     *
     * Die Challenge wird Base64url-kodiert und wird verwendet, um Replay-Attacken zu verhindern.
     * Sie muss vom Benutzer signiert werden und die Signatur wird verifiziert.
     *
     * @return Base64url-kodierte 32-Byte Challenge
     */
    public String generateChallenge() {
        byte[] bytes = new byte[CHALLENGE_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // ---------------------------------------------------------------- Registration

    /**
     * Erstellt einen PublicKeyCredentialCreationOptions JSON-String für navigator.credentials.create().
     *
     * Diese Optionen werden an den Browser übertragen, der damit die WebAuthn-Registrierungszeremonie
     * startet. Die Optionen enthalten Challenge, RP-ID, User-Information und die erlaubten
     * Kryptographie-Algorithmen.
     *
     * @param userId Die interne Benutzer-ID
     * @param email Die E-Mail-Adresse des Benutzers
     * @param challengeB64 Die Base64url-kodierte Challenge
     * @return JSON String mit PublicKeyCredentialCreationOptions
     */
    public String buildRegistrationOptions(Long userId, String email, String challengeB64) {
        String rpId   = mfaProperties.getWebauthn().getRpId();
        String rpName = mfaProperties.getWebauthn().getRpName();

        // Prevent duplicate registrations of the same authenticator
        List<Map<String, Object>> excludeCredentials = userAPI.getWebAuthnCredentials(userId)
                .stream()
                .map(c -> Map.<String, Object>of(
                        "type", "public-key",
                        "id",   c.credentialId()))
                .toList();

        Map<String, Object> options = new LinkedHashMap<>();
        options.put("challenge", challengeB64);
        options.put("rp", Map.of("id", rpId, "name", rpName));
        options.put("user", Map.of(
                "id",          Base64.getUrlEncoder().withoutPadding()
                                     .encodeToString(userId.toString().getBytes(StandardCharsets.UTF_8)),
                "name",        email,
                "displayName", email));
        options.put("pubKeyCredParams", List.of(
                Map.of("type", "public-key", "alg", -7),   // ES256
                Map.of("type", "public-key", "alg", -257)  // RS256
        ));
        options.put("authenticatorSelection", Map.of(
                "residentKey",        "preferred",
                "userVerification",   "preferred"));
        options.put("timeout",             60000);
        options.put("attestation",         "none");
        options.put("excludeCredentials",  excludeCredentials);

        try {
            return objectConverter.getJsonConverter().writeValueAsString(options);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialise registration options", e);
        }
    }

    /**
     * Verifiziert die Registrierungsantwort des Clients und persistiert den Credential.
     *
     * Überprüfungen: Challenge-Match, RP-ID Hash, User-Presence Flag.
     * Für ein Production-System sollte vollständige Attestation-Verifizierung und
     * CBOR-Parsing hinzugefügt werden.
     *
     * @param userId Die interne Benutzer-ID
     * @param responseJson JSON von {@code navigator.credentials.create()}
     * @param expectedChallenge Die Base64url Challenge, die an den Client gesendet wurde
     * @param deviceName Die vom Benutzer gewählte Gerätebezeichnung
     * @return Das persistierte WebAuthnCredentialDTO
     * @throws BadCredentialsException wenn die Verifizierung fehlschlägt
     */
    public WebAuthnCredentialDTO verifyAndSaveRegistration(Long userId,
                                                           String responseJson,
                                                           String expectedChallenge,
                                                           String deviceName) {
        try {
            Map<String, Object> response = readObject(responseJson, "registration response");
            Map<String, Object> responseData = requiredObject(response, "response", "registration response.response");

            String clientDataJson = requiredString(responseData, "clientDataJSON", "clientDataJSON");
            String attestationObjectBase64 = requiredString(responseData, "attestationObject", "attestationObject");
            List<String> transports = extractTransports(response, responseData);

            byte[] clientDataBytes = decodeBase64Url(clientDataJson, "clientDataJSON");
            byte[] attestationObjectBytes = decodeBase64Url(attestationObjectBase64, "attestationObject");

            RegistrationRequest registrationRequest = new RegistrationRequest(
                    attestationObjectBytes,
                    clientDataBytes
            );

            ServerProperty serverProperty = new ServerProperty(
                    getValidatedOrigin(clientDataBytes),
                    mfaProperties.getWebauthn().getRpId(),
                    new DefaultChallenge(expectedChallenge),
                    null // Token Binding nicht erwartet
            );

            RegistrationParameters registrationParameters = new RegistrationParameters(
                    serverProperty,
                    // Wenn wir Attestation Statements (z.B. Yubico Root CA) prüfen wollen,
                    // müssten wir hier true sagen und TrustAnchors konfiguriert haben.
                    false
            );

            RegistrationData registrationData = webAuthnManager.verify(registrationRequest, registrationParameters);

            byte[] credentialIdBytes = registrationData.getAttestationObject().getAuthenticatorData().getAttestedCredentialData().getCredentialId();
            COSEKey coseKey = registrationData.getAttestationObject().getAuthenticatorData().getAttestedCredentialData().getCOSEKey();
            long signCount = registrationData.getAttestationObject().getAuthenticatorData().getSignCount();

            String credentialId = Base64.getUrlEncoder().withoutPadding().encodeToString(credentialIdBytes);
            // Speichere COSE Key als Base64Url-String (UserAPI erwartet String)
            byte[] coseKeyBytes = objectConverter.getCborConverter().writeValueAsBytes(coseKey);
            String publicKeyCose = Base64.getUrlEncoder().withoutPadding().encodeToString(coseKeyBytes);

            if (userAPI.findWebAuthnCredentialById(credentialId).isPresent()) {
                throw new BadCredentialsException("Credential already registered");
            }

            return userAPI.registerWebAuthnCredential(
                    userId, credentialId, publicKeyCose, signCount, deviceName, transports);

        } catch (BadCredentialsException e) {
            throw e;
        } catch (Exception e) {
            throw new BadCredentialsException("WebAuthn registration verification failed: " + e.getMessage(), e);
        }
    }

    /**
     * Erstellt einen PublicKeyCredentialRequestOptions JSON-String für navigator.credentials.get().
     *
     * Diese Optionen werden an den Browser übertragen, der damit die WebAuthn-Authentifizierungszeremonie
     * startet. Die Optionen enthalten Challenge, RP-ID und eine Liste der erlaubten Credentials
     * mit deren Transport-Informationen.
     *
     * @param userId Die interne Benutzer-ID
     * @param challengeB64 Die Base64url-kodierte Challenge
     * @return JSON String mit PublicKeyCredentialRequestOptions
     */
    public String buildAuthenticationOptions(Long userId, String challengeB64) {
        String rpId = mfaProperties.getWebauthn().getRpId();

        List<Map<String, Object>> allowCredentials = userAPI.getWebAuthnCredentials(userId)
                .stream()
                .map(c -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("type", "public-key");
                    entry.put("id", c.credentialId());
                    // Include stored transports so the browser can pick the right transport
                    // (e.g. "hybrid") automatically — avoids showing a QR code every time.
                    if (c.transports() != null && !c.transports().isEmpty()) {
                        entry.put("transports", c.transports());
                    }
                    return entry;
                })
                .toList();

        Map<String, Object> options = new LinkedHashMap<>();
        options.put("challenge",          challengeB64);
        options.put("rpId",               rpId);
        options.put("allowCredentials",   allowCredentials);
        options.put("userVerification",   "preferred");
        options.put("timeout",            60000);

        try {
            return objectConverter.getJsonConverter().writeValueAsString(options);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialise authentication options", e);
        }
    }

    /**
     * Verifiziert die Assertion-Antwort des Authenticators.
     *
     * Überprüfungen: Challenge-Match, RP-ID, User-Presence Flag, Sign-Count Monotonizität.
     * Signatur-Verifizierung über authenticatorData + clientDataHash benötigt den gespeicherten
     * COSE Public Key. Für Production sollte vollständige ECDSA/RSA Verifizierung hinzugefügt werden.
     *
     * @param userId Die interne Benutzer-ID
     * @param assertionJson JSON von {@code navigator.credentials.get()}
     * @param expectedChallenge Die Base64url Challenge, die an den Client gesendet wurde
     * @throws BadCredentialsException wenn die Verifizierung fehlschlägt oder Cloning erkannt wird
     */
    public void verifyAssertion(Long userId, String assertionJson, String expectedChallenge) {
        try {
            Map<String, Object> assertion = readObject(assertionJson, "assertion response");
            String credentialId = requiredString(assertion, "id", "assertion response.id");

            WebAuthnCredentialDTO stored = userAPI.findWebAuthnCredentialById(credentialId)
                    .orElseThrow(() -> new BadCredentialsException("Unknown credential"));

            if (!stored.userId().equals(userId)) {
                throw new BadCredentialsException("Credential does not belong to this user");
            }

            Map<String, Object> responseData = requiredObject(assertion, "response", "assertion response.response");

            String clientDataJson = requiredString(responseData, "clientDataJSON", "clientDataJSON");
            String authenticatorData = requiredString(responseData, "authenticatorData", "authenticatorData");
            String signature = requiredString(responseData, "signature", "signature");
            String userHandle = (String) responseData.get("userHandle");

            byte[] clientDataBytes = decodeBase64Url(clientDataJson, "clientDataJSON");
            byte[] authenticatorDataBytes = decodeBase64Url(authenticatorData, "authenticatorData");
            byte[] signatureBytes = decodeBase64Url(signature, "signature");
            byte[] userHandleBytes = userHandle != null ? decodeBase64Url(userHandle, "userHandle") : null;
            byte[] credentialIdBytes = Base64.getUrlDecoder().decode(normaliseB64(credentialId));

            AuthenticationRequest authenticationRequest = new AuthenticationRequest(
                    credentialIdBytes,
                    userHandleBytes,
                    authenticatorDataBytes,
                    clientDataBytes,
                    signatureBytes
            );

            ServerProperty serverProperty = new ServerProperty(
                    getValidatedOrigin(clientDataBytes),
                    mfaProperties.getWebauthn().getRpId(),
                    new DefaultChallenge(expectedChallenge),
                    null
            );

            byte[] coseKeyBytes = Base64.getUrlDecoder().decode(normaliseB64(stored.publicKeyCose()));
            COSEKey coseKey = objectConverter.getCborConverter().readValue(coseKeyBytes, COSEKey.class);

            AttestedCredentialData acd = new AttestedCredentialData(
                    AAGUID.ZERO,
                    credentialIdBytes,
                    coseKey
            );

            Authenticator authenticator = new AuthenticatorImpl(
                    acd,
                    new NoneAttestationStatement(),
                    stored.signCount()
            );

            AuthenticationParameters authenticationParameters = new AuthenticationParameters(
                    serverProperty,
                    authenticator,
                    null, // allowCredentials
                    false, // userVerification
                    true   // userPresence
            );

            AuthenticationData authenticationData = webAuthnManager.verify(authenticationRequest, authenticationParameters);

            long newSignCount = authenticationData.getAuthenticatorData().getSignCount();
            userAPI.updateWebAuthnSignCount(credentialId, newSignCount);

        } catch (BadCredentialsException e) {
            throw e;
        } catch (Exception e) {
            throw new BadCredentialsException("WebAuthn assertion verification failed: " + e.getMessage(), e);
        }
    }



    // Helper method to retrieve valid origin from payload to feed into WebAuthn4J
    private Origin getValidatedOrigin(byte[] clientDataBytes) {
        String originStr;
        try {
            String clientDataStr = new String(clientDataBytes, StandardCharsets.UTF_8);
            Map<String, Object> clientData = objectConverter.getJsonConverter().readValue(clientDataStr, Map.class);
            originStr = (String) clientData.get("origin");
        } catch (Exception e) {
            throw new BadCredentialsException("Failed to extract origin from clientData", e);
        }

        List<String> allowed = Optional.ofNullable(mfaProperties.getWebauthn().getAllowedOrigins())
                .orElse(List.of())
                .stream().map(String::strip).toList();
        if (allowed.isEmpty()) {
            throw new BadCredentialsException("No allowed origins configured");
        }
        if (!allowed.contains(originStr != null ? originStr.strip() : null)) {
            throw new BadCredentialsException("Origin not allowed: " + originStr);
        }
        return new Origin(originStr);
    }


    // ---------------------------------------------------------------- Private helpers

    // verifyClientData entfernt, da webauthn4j das übernimmt.
    // verifyOrigin integriert in getValidatedOrigin.

    private byte[] decodeBase64Url(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadCredentialsException("Missing " + fieldName);
        }
        try {
            return Base64.getUrlDecoder().decode(normaliseB64(value));
        } catch (IllegalArgumentException e) {
            throw new BadCredentialsException("Invalid base64url in " + fieldName, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readObject(String json, String label) {
        try {
            Object parsed = objectConverter.getJsonConverter().readValue(json, Map.class);
            if (parsed instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
            throw new BadCredentialsException("Invalid " + label + " payload");
        } catch (BadCredentialsException e) {
            throw e;
        } catch (Exception e) {
            throw new BadCredentialsException("Invalid " + label + " JSON", e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readObject(byte[] json, String label) {
        try {
            Object parsed = objectConverter.getJsonConverter().readValue(new java.io.ByteArrayInputStream(json), Map.class);
            if (parsed instanceof Map<?, ?> map) {
                return (Map<String, Object>) map;
            }
            throw new BadCredentialsException("Invalid " + label + " payload");
        } catch (BadCredentialsException e) {
            throw e;
        } catch (Exception e) {
            throw new BadCredentialsException("Invalid " + label + " JSON", e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> requiredObject(Map<String, Object> source, String key, String label) {
        Object value = source.get(key);
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new BadCredentialsException("Missing or invalid " + label);
    }

    private String requiredString(Map<String, Object> source, String key, String label) {
        Object value = source.get(key);
        if (value instanceof String s && !s.isBlank()) {
            return s;
        }
        throw new BadCredentialsException("Missing or invalid " + label);
    }

    private String normaliseB64(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.replace('+', '-').replace('/', '_').trim();
        int padding = normalized.length() % 4;
        if (padding == 2) {
            normalized += "==";
        } else if (padding == 3) {
            normalized += "=";
        } else if (padding == 1) {
            throw new BadCredentialsException("Invalid base64url input length");
        }
        return normalized;
    }

    private List<String> extractTransports(Map<String, Object> credential,
                                           Map<String, Object> responseObj) {
        Object t = responseObj.get("transports");
        List<String> responseTransports = sanitizeTransports(t);
        if (!responseTransports.isEmpty()) {
            return responseTransports;
        }
        t = credential.get("transports");
        List<String> topLevelTransports = sanitizeTransports(t);
        if (!topLevelTransports.isEmpty()) {
            return topLevelTransports;
        }
        return List.of();
    }

    private List<String> sanitizeTransports(Object value) {
        if (!(value instanceof List<?> list) || list.isEmpty()) {
            return List.of();
        }
        List<String> sanitized = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof String transport) {
                String normalized = transport.trim().toLowerCase(Locale.ROOT);
                if (ALLOWED_TRANSPORTS.contains(normalized)) {
                    sanitized.add(normalized);
                }
            }
        }
        return sanitized.stream().distinct().toList();
    }
}

