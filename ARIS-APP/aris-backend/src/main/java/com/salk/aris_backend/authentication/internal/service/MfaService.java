package com.salk.aris_backend.authentication.internal.service;

import com.salk.aris_backend.authentication.internal.config.MfaProperties;
import com.salk.aris_backend.authentication.internal.security.MfaFactors;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import com.salk.aris_backend.usermanagement.api.WebAuthnCredentialDTO;
import dev.samstevens.totp.exceptions.QrGenerationException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MfaService orchestriert die Multi-Faktor-Authentifizierung (MFA).
 *
 * <p>Ab Spring Security 7 basiert der MFA-Workflow auf {@code FactorGrantedAuthority}:
 * Nach dem Passwort-Login enthält das {@code Authentication}-Objekt bereits
 * {@code FACTOR_PASSWORD} (automatisch gesetzt von {@code DaoAuthenticationProvider}).
 * Nach erfolgreicher Verifizierung des zweiten Faktors (TOTP oder WebAuthn) wird die
 * Authentifizierung um {@value MfaFactors#TOTP} bzw. {@value MfaFactors#WEBAUTHN}
 * erweitert und im SecurityContext gespeichert.
 *
 * <p>Verwendete Session-Attribute:
 * <ul>
 *   <li>{@code SESSION_REMEMBER_ME}       – Remember-Me-Präferenz bis nach MFA gespeichert</li>
 *   <li>{@code SESSION_TOTP_PENDING_SECRET} – plain-text TOTP-Secret während Registrierung</li>
 *   <li>{@code SESSION_WEBAUTHN_REG_CHALLENGE}  – Base64url Challenge für Registrierung</li>
 *   <li>{@code SESSION_WEBAUTHN_AUTH_CHALLENGE} – Base64url Challenge für Authentifizierung</li>
 * </ul>
 */
@Service
public class MfaService {

    public static final String SESSION_REMEMBER_ME           = "MFA_REMEMBER_ME";
    public static final String SESSION_TOTP_PENDING_SECRET   = "TOTP_PENDING_SECRET";
    public static final String SESSION_WEBAUTHN_REG_CHALLENGE  = "WEBAUTHN_REG_CHALLENGE";
    public static final String SESSION_WEBAUTHN_AUTH_CHALLENGE = "WEBAUTHN_AUTH_CHALLENGE";

    private final TotpService totpService;
    private final WebAuthnService webAuthnService;
    private final UserAPI userAPI;
    private final MfaProperties mfaProperties;
    private final SecurityContextRepository securityContextRepository;
    private final RememberMeServices rememberMeServices;

    public MfaService(TotpService totpService,
                      WebAuthnService webAuthnService,
                      UserAPI userAPI,
                      MfaProperties mfaProperties,
                      SecurityContextRepository securityContextRepository,
                      RememberMeServices rememberMeServices) {
        this.totpService = totpService;
        this.webAuthnService = webAuthnService;
        this.userAPI = userAPI;
        this.mfaProperties = mfaProperties;
        this.securityContextRepository = securityContextRepository;
        this.rememberMeServices = rememberMeServices;
    }

    // ---------------------------------------------------------------- Core: factor promotion

    /**
     * Erweitert die aktuelle Authentifizierung im SecurityContext um die angegebene
     * Faktor-Autorität und speichert den aktualisierten Kontext in der Session.
     *
     * <p>Gibt auch den Remember-Me-Token aus, wenn der Benutzer diesen beim Login
     * angefordert hat und der Session-Marker noch gesetzt ist.
     *
     * @param factorAuthority Die hinzuzufügende Faktor-Autorität (z.B. {@link MfaFactors#TOTP})
     * @param request          Der HTTP-Request
     * @param response         Der HTTP-Response
     * @throws BadCredentialsException wenn keine aktive Authentifizierung vorhanden ist
     */
    private void promoteWithFactor(String factorAuthority,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        if (current == null || !current.isAuthenticated()) {
            throw new BadCredentialsException("No active authentication to promote");
        }

        List<GrantedAuthority> updatedAuthorities = new ArrayList<>(current.getAuthorities());
        updatedAuthorities.add(() -> factorAuthority);

        Authentication promoted = new UsernamePasswordAuthenticationToken(
                current.getPrincipal(),
                null,
                updatedAuthorities
        );

        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(promoted);
        SecurityContextHolder.setContext(ctx);
        securityContextRepository.saveContext(ctx, request, response);

        HttpSession session = request.getSession(false);
        if (session != null && Boolean.TRUE.equals(session.getAttribute(SESSION_REMEMBER_ME))) {
            session.removeAttribute(SESSION_REMEMBER_ME);
            rememberMeServices.loginSuccess(request, response, promoted);
        }
    }

    // ---------------------------------------------------------------- TOTP setup

    /**
     * Startet die TOTP-Registrierung für einen Benutzer.
     *
     * @param email   Die E-Mail-Adresse des Benutzers
     * @param request Der HTTP-Request
     * @return Map mit "secret" (Klartext) und "qrCodeDataUri"
     * @throws QrGenerationException wenn die QR-Code-Generierung fehlschlägt
     */
    public Map<String, String> startTotpSetup(String email, HttpServletRequest request)
            throws QrGenerationException {
        String plainSecret = totpService.generateSecret();
        request.getSession(true).setAttribute(SESSION_TOTP_PENDING_SECRET, plainSecret);
        String qrUri = totpService.buildQrCodeDataUri(email, plainSecret);
        return Map.of("secret", plainSecret, "qrCodeDataUri", qrUri);
    }

    /**
     * Bestätigt die TOTP-Registrierung, aktiviert TOTP und erteilt dem aktuellen
     * Benutzer sofort die {@link MfaFactors#TOTP}-Autorität.
     *
     * @param email   Die E-Mail-Adresse des Benutzers
     * @param code    Der 6-stellige Bestätigungs-Code
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     * @throws BadCredentialsException wenn der Code falsch ist oder kein Setup ausstehend ist
     */
    public void confirmTotpSetup(String email, String code,
                                 HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        String plainSecret = session == null ? null
                : (String) session.getAttribute(SESSION_TOTP_PENDING_SECRET);
        if (plainSecret == null) {
            throw new BadCredentialsException("No pending TOTP setup – call setup first");
        }
        if (!totpService.verifyCode(plainSecret, code)) {
            throw new BadCredentialsException("Invalid TOTP code");
        }
        String encrypted = totpService.encrypt(plainSecret);
        userAPI.setTotpSecret(email, encrypted);
        userAPI.enableTotp(email, true);
        session.removeAttribute(SESSION_TOTP_PENDING_SECRET);

        // Grant FACTOR_TOTP immediately so the user gains full access without re-login
        promoteWithFactor(MfaFactors.TOTP, request, response);
    }

    /**
     * Deaktiviert TOTP für einen Benutzer.
     *
     * @param email Die E-Mail-Adresse des Benutzers
     */
    public void disableTotp(String email) {
        userAPI.enableTotp(email, false);
    }

    // ---------------------------------------------------------------- TOTP verification (login)

    /**
     * Verifiziert einen TOTP-Code als zweiten Faktor und befördert die Authentifizierung
     * um {@link MfaFactors#TOTP}.
     *
     * @param email    Die E-Mail-Adresse des Benutzers
     * @param code     Der 6-stellige TOTP-Code
     * @param request  Der HTTP-Request
     * @param response Der HTTP-Response
     * @throws BadCredentialsException wenn der Code falsch ist oder TOTP nicht konfiguriert ist
     */
    public void verifyTotpLogin(String email, String code,
                                HttpServletRequest request, HttpServletResponse response) {
        String encryptedSecret = userAPI.getTotpSecret(email)
                .orElseThrow(() -> new BadCredentialsException("TOTP not configured"));
        String plainSecret = totpService.decrypt(encryptedSecret);
        if (!totpService.verifyCode(plainSecret, code)) {
            throw new BadCredentialsException("Invalid TOTP code");
        }
        promoteWithFactor(MfaFactors.TOTP, request, response);
    }

    // ---------------------------------------------------------------- WebAuthn registration

    /**
     * Startet eine WebAuthn-Registrierungszeremonie.
     *
     * @param userId      Die interne Benutzer-ID
     * @param email       Die E-Mail-Adresse des Benutzers
     * @param request     Der HTTP-Request
     * @return JSON-String mit PublicKeyCredentialCreationOptions
     */
    public String startWebAuthnRegistration(Long userId, String email, HttpServletRequest request) {
        String challengeB64 = webAuthnService.generateChallenge();
        request.getSession(true).setAttribute(SESSION_WEBAUTHN_REG_CHALLENGE, challengeB64);
        return webAuthnService.buildRegistrationOptions(userId, email, challengeB64);
    }

    /**
     * Schließt eine WebAuthn-Registrierungszeremonie ab und speichert den Credential.
     *
     * @param userId       Die interne Benutzer-ID
     * @param responseJson JSON von {@code navigator.credentials.create()}
     * @param deviceName   Benutzerfreundliche Gerätebezeichnung
     * @param request      Der HTTP-Request
     * @return Das persistierte WebAuthnCredentialDTO
     * @throws BadCredentialsException wenn die Verifizierung fehlschlägt
     */
    public WebAuthnCredentialDTO finishWebAuthnRegistration(Long userId,
                                                             String responseJson,
                                                             String deviceName,
                                                             HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String challenge = session == null ? null
                : (String) session.getAttribute(SESSION_WEBAUTHN_REG_CHALLENGE);
        if (challenge == null) throw new BadCredentialsException("No pending WebAuthn registration");

        WebAuthnCredentialDTO saved = webAuthnService.verifyAndSaveRegistration(
                userId, responseJson, challenge, deviceName);
        session.removeAttribute(SESSION_WEBAUTHN_REG_CHALLENGE);
        return saved;
    }

    // ---------------------------------------------------------------- WebAuthn authentication (login)

    /**
     * Startet eine WebAuthn-Authentifizierungszeremonie.
     *
     * @param userId  Die interne Benutzer-ID
     * @param request Der HTTP-Request
     * @return JSON-String mit PublicKeyCredentialRequestOptions
     */
    public String startWebAuthnAuthentication(Long userId, HttpServletRequest request) {
        String challengeB64 = webAuthnService.generateChallenge();
        request.getSession(true).setAttribute(SESSION_WEBAUTHN_AUTH_CHALLENGE, challengeB64);
        return webAuthnService.buildAuthenticationOptions(userId, challengeB64);
    }

    /**
     * Schließt eine WebAuthn-Authentifizierungszeremonie ab und befördert die
     * Authentifizierung um {@link MfaFactors#WEBAUTHN}.
     *
     * @param userId        Die interne Benutzer-ID
     * @param assertionJson JSON von {@code navigator.credentials.get()}
     * @param request       Der HTTP-Request
     * @param response      Der HTTP-Response
     * @throws BadCredentialsException wenn die Verifizierung fehlschlägt
     */
    public void finishWebAuthnAuthentication(Long userId,
                                              String assertionJson,
                                              HttpServletRequest request,
                                              HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        String challenge = session == null ? null
                : (String) session.getAttribute(SESSION_WEBAUTHN_AUTH_CHALLENGE);
        if (challenge == null) throw new BadCredentialsException("No pending WebAuthn authentication");

        webAuthnService.verifyAssertion(userId, assertionJson, challenge);
        session.removeAttribute(SESSION_WEBAUTHN_AUTH_CHALLENGE);
        promoteWithFactor(MfaFactors.WEBAUTHN, request, response);
    }

    // ---------------------------------------------------------------- Helpers

    /**
     * Gibt die aktiven MFA-Methoden eines Benutzers zurück.
     *
     * @param userId      Die interne Benutzer-ID
     * @param totpEnabled Ob TOTP aktiviert ist
     * @return Liste mit aktiven Methoden (z.B. ["TOTP", "WEBAUTHN"])
     */
    public List<String> getActiveMfaMethods(Long userId, Boolean totpEnabled) {
        List<String> methods = new ArrayList<>();
        if (Boolean.TRUE.equals(totpEnabled)) methods.add("TOTP");
        if (userAPI.hasWebAuthnCredentials(userId)) methods.add("WEBAUTHN");
        return methods;
    }

    /**
     * Prüft ob MFA global erforderlich ist.
     *
     * @return true wenn MFA für alle Benutzer erforderlich ist
     */
    public boolean isMfaRequired() {
        return mfaProperties.isRequired();
    }
}
