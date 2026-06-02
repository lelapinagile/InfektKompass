package com.salk.aris_backend.authentication.internal.service;

import com.salk.aris_backend.authentication.internal.DTO.UserDetailResponseDTO;
import com.salk.aris_backend.authentication.internal.config.MfaProperties;
import com.salk.aris_backend.authentication.internal.security.AuthenticationUserDetails;
import com.salk.aris_backend.authentication.internal.security.MfaFactors;
import com.salk.aris_backend.email.api.EmailAPI;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import com.salk.aris_backend.usermanagement.api.InvitationDelivery;
import com.salk.aris_backend.usermanagement.api.UserCreationCommand;
import com.salk.aris_backend.usermanagement.api.UserDTO;
import com.salk.aris_backend.authentication.internal.service.MfaService;
import com.salk.aris_backend.usermanagement.api.UserSecurityDetailsDTO;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.RememberMeAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * AuthenticationService verwaltet die Benutzer-Authentifizierung und Anmeldeprozesse.
 *
 * Dieser Service stellt umfassende Authentifizierungsfunktionen bereit, darunter:
 * - Magic Link basierte Benutzer-Onboarding (einladungsbasierte Registrierung)
 * - Passwort-Reset mit Magic Links
 * - Primäre Authentifizierung mit Benutzername/Passwort
 * - Multi-Faktor-Authentifizierung (MFA) Orchestrierung
 * - Session-Verwaltung und Benutzer-Logout
 * - Remember-Me Funktionalität für persistente Logins
 * Der Service integriert mit Spring Security, der Email-API und der Benutzerverwaltungs-API.
 */
@Service
public class AuthenticationService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    @Value("${server.servlet.session.cookie.name}")
    private String sessionCookieName;

    @Value("${magic-link.ttl-hours.onboarding:24}")
    private int onboardingTtlHours;

    @Value("${magic-link.ttl-hours.reset:2}")
    private int resetTtlHours;

    @Value("${frontend.origin:http://localhost:3000}")
    private String frontendBaseUrl;

    private final PasswordEncoder passwordEncoder;
    private final UserAPI userAPI;
    private final EmailAPI emailAPI;
    private final AuthenticationManager authenticationManager;
    private final RememberMeServices rememberMeServices;
    private final SessionRegistry sessionRegistry;
    private final SecurityContextRepository securityContextRepository;
    private final PersistentTokenRepository tokenRepository;
    private final MfaService mfaService;
    private final MfaProperties mfaProperties;

    public AuthenticationService(
            PasswordEncoder passwordEncoder,
            UserAPI userLookupService,
            EmailAPI emailAPI,
            AuthenticationManager authenticationManager,
            RememberMeServices rememberMeServices,
            SessionRegistry sessionRegistry,
            PersistentTokenRepository tokenRepository,
            SecurityContextRepository securityContextRepository,
            MfaService mfaService,
            MfaProperties mfaProperties
    ) {
        this.passwordEncoder = passwordEncoder;
        this.userAPI = userLookupService;
        this.emailAPI = emailAPI;
        this.authenticationManager = authenticationManager;
        this.rememberMeServices = rememberMeServices;
        this.sessionRegistry = sessionRegistry;
        this.tokenRepository = tokenRepository;
        this.securityContextRepository = securityContextRepository;
        this.mfaService = mfaService;
        this.mfaProperties = mfaProperties;
    }

    // ----------------------------------------------------------------
    // USER PROVISIONING (Admin-triggered)
    // ----------------------------------------------------------------

    private record CreationResult(UserDTO user, String magicLinkUrl) {}

    private CreationResult createUserInternal(String firstname, String lastname, String email,
                                              InvitationDelivery delivery) {
        String plainToken = generateToken();
        String tokenHash = passwordEncoder.encode(plainToken);
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(onboardingTtlHours);

        UserCreationCommand command = new UserCreationCommand(
                firstname,
                lastname,
                email.toLowerCase(),
                passwordEncoder.encode(generateToken()),
                true,
                true,
                tokenHash,
                expiresAt,
                delivery
        );

        UserDTO created = userAPI.createUser(command);
        String magicLinkUrl = frontendBaseUrl + "/auth/magic?token=" + plainToken;
        return new CreationResult(created, magicLinkUrl);
    }

    @Transactional
    public UserDTO createUserAndSendEmail(String firstname, String lastname, String email) {
        CreationResult result = createUserInternal(firstname, lastname, email, InvitationDelivery.EMAIL);
        emailAPI.sendMagicLinkEmail(email, result.magicLinkUrl(), firstname, lastname, false);
        return result.user();
    }

    @Transactional
    public String createUserAndGetLink(String firstname, String lastname, String email) {
        return createUserInternal(firstname, lastname, email, InvitationDelivery.LINK).magicLinkUrl();
    }

    @Transactional
    public void reinviteUserByEmail(String email, String firstname, String lastname) {
        String plainToken = generateToken();
        userAPI.setMagicLink(email, passwordEncoder.encode(plainToken),
                LocalDateTime.now().plusHours(onboardingTtlHours));
        String magicLinkUrl = frontendBaseUrl + "/auth/magic?token=" + plainToken;
        emailAPI.sendMagicLinkEmail(email, magicLinkUrl, firstname, lastname, false);
    }

    @Transactional
    public String reinviteUserGetLink(String email) {
        String plainToken = generateToken();
        userAPI.setMagicLink(email, passwordEncoder.encode(plainToken),
                LocalDateTime.now().plusHours(onboardingTtlHours));
        return frontendBaseUrl + "/auth/magic?token=" + plainToken;
    }

    /**
     * Generiert einen neuen Magic Link für den Passwort-Reset eines existierenden Benutzers.
     *
     * Diese Methode invalidiert alle bestehenden Sessions des Benutzers und versendet
     * eine E-Mail mit einem neuen Magic Link zum Passwort-Reset.
     *
     * @param email Die E-Mail-Adresse des Benutzers
     * @param firstname Der Vorname des Benutzers für die E-Mail
     * @param lastname Der Nachname des Benutzers für die E-Mail
     */
    @Transactional
    public void resetPasswordWithMagicLink(String email, String firstname, String lastname) {
        String plainToken = generateToken();
        String tokenHash = passwordEncoder.encode(plainToken);
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(resetTtlHours);

        userAPI.setMagicLink(email, tokenHash, expiresAt);
        invalidateUserSession(email);

        String magicLinkUrl = frontendBaseUrl + "/auth/magic?token=" + plainToken;
        emailAPI.sendMagicLinkEmail(email, magicLinkUrl, firstname, lastname, true);
    }

    @Transactional
    public String resetPasswordGetLink(String email) {
        String plainToken = generateToken();
        String tokenHash = passwordEncoder.encode(plainToken);
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(resetTtlHours);

        userAPI.setMagicLink(email, tokenHash, expiresAt);
        invalidateUserSession(email);

        return frontendBaseUrl + "/auth/magic?token=" + plainToken;
    }

    /**
     * Generiert einen kryptographisch sicheren zufälligen Token.
     *
     * Der Token wird Base64url-kodiert und ist geeignet für Magic Links und
     * sichere Token-basierte Authentifizierung.
     *
     * @return Ein zufälliger Base64url-kodierter Token
     */
    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Löscht die Session des aktuell angemeldeten Benutzers.
     *
     * Diese Methode löscht die Authentication aus dem SecurityContext, entfernt alle
     * Remember-Me Tokens und löscht alle relevanten Cookies (Session, XSRF, Remember-Me).
     *
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     */
    public void clearSession(HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth != null && auth.getPrincipal() instanceof UserDetails user) {
            userAPI.updateLastActive(user.getUsername());
            tokenRepository.removeUserTokens(user.getUsername());
        }

        if (auth != null) {
            new SecurityContextLogoutHandler().logout(request, response, auth);
        }

        clearCookie(response, this.sessionCookieName, request.getContextPath(), request.isSecure());
        clearCookie(response, "XSRF-TOKEN", request.getContextPath(), request.isSecure());
        clearCookie(response, "remember-me", request.getContextPath(), request.isSecure());
    }

    /**
     * Führt einen Magic-Link basierten Login durch.
     *
     * Diese Methode validiert den Magic-Link Token gegen den gespeicherten BCrypt-Hash,
     * prüft die Ablaufzeit, konsumiert den Token, erstellt eine Session und gibt zurück,
     * ob der Benutzer sein Passwort ändern muss.
     *
     * @param token Der von der E-Mail kommende Magic-Link Token
     * @param email Die E-Mail-Adresse des Benutzers
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     * @return true wenn der Benutzer sein Passwort ändern muss, false sonst
     * @throws BadCredentialsException wenn der Token ungültig oder abgelaufen ist
     */
    public boolean magicLogin(String token, String email,
                              HttpServletRequest request, HttpServletResponse response) {
        var userDTO = userAPI.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid token or email"));

        var secDetails = userAPI.getUserSecurityDetailsByEmail(email.toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid token or email"));

        if (!userAPI.validateAndConsumeMagicLink(email.toLowerCase(), token)) {
            throw new BadCredentialsException("Invalid or expired magic link");
        }

        var authDetails = new AuthenticationUserDetails(secDetails);
        Authentication auth = new UsernamePasswordAuthenticationToken(
                authDetails, null, authDetails.getAuthorities());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        sessionRegistry.registerNewSession(request.getSession().getId(), auth.getPrincipal());

        userAPI.updateLastActive(email.toLowerCase());

        return Boolean.TRUE.equals(userDTO.mustChangePassword());
    }

    /**
     * Ändert das Passwort des aktuell angemeldeten Benutzers.
     *
     * Diese Methode setzt das neue Passwort, löscht das Flag mustChangePassword und
     * setzt das Flag completedSignup auf true. Die Session wird invalidiert, um ein
     * Neu-Login mit dem neuen Passwort zu erzwingen.
     *
     * @param newPassword Das neue Passwort des Benutzers
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     * @throws BadCredentialsException wenn der Benutzer nicht authentifiziert ist
     */
    @Transactional
    public void changePassword(String newPassword, HttpServletRequest request, HttpServletResponse response) {
        var authDetails = getUserDetailsFromSession();
        if (authDetails == null) {
            throw new BadCredentialsException("Not authenticated");
        }
        String email = authDetails.getUsername();
        String newHash = passwordEncoder.encode(newPassword);

        userAPI.setPassword(email, newHash);
        userAPI.setMustChangePassword(email, false);
        userAPI.setCompletedSignup(email, true);

        // Refresh the session so the updated principal is loaded
        invalidateUserSession(email);
    }

    /**
     * Result of a primary (password) login.
     *
     * @param requiresPasswordChange true if the user must set a new password
     * @param mfaPending             true if MFA challenge is now required before full access
     * @param activeMfaMethods       list of enrolled MFA methods ("TOTP", "WEBAUTHN"); empty when mfaPending=false
     * @param mfaSetupRequired       true when MFA is globally required but the user has no method enrolled yet
     */
    public record LoginResult(boolean requiresPasswordChange,
                               boolean mfaPending,
                               java.util.List<String> activeMfaMethods,
                               boolean mfaSetupRequired) {}

    /**
     * Führt einen primären Login mit Benutzername und Passwort durch.
     *
     * Diese Methode authentifiziert den Benutzer über Spring Security, prüft dann ob
     * MFA aktiviert ist, und gibt das Ergebnis zurück. Wenn MFA erforderlich ist, wird
     * die Authentifizierung zurückgehalten, bis MFA abgeschlossen ist.
     *
     * @param email Die E-Mail-Adresse des Benutzers
     * @param password Das Passwort des Benutzers
     * @param rememberMe Ob ein persistenter Remember-Me Token erstellt werden soll
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     * @return LoginResult mit Informationen zu Passwortänderung, MFA-Status und Setup-Anforderungen
     */
    public LoginResult login(String email, String password, boolean rememberMe,
                             HttpServletRequest request, HttpServletResponse response) {

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email.toLowerCase(), password)
        );

        var secDetails = userAPI.getUserSecurityDetailsByEmail(email.toLowerCase()).orElseThrow();
        boolean mustChange     = Boolean.TRUE.equals(secDetails.mustChangePassword());
        boolean totpEnabled    = Boolean.TRUE.equals(secDetails.totpEnabled());
        boolean webAuthnEnabled = Boolean.TRUE.equals(secDetails.webAuthnEnabled());
        boolean hasMfa         = totpEnabled || webAuthnEnabled;
        boolean mfaRequired    = mfaService.isMfaRequired();

        java.util.List<String> methods = mfaService.getActiveMfaMethods(
                secDetails.userId(), secDetails.totpEnabled());

        // Always persist the partial authentication (FACTOR_PASSWORD) in the SecurityContext.
        // When MFA is enrolled the client receives mfaPending=true and must complete a second
        // factor via /api/auth/mfa/** before accessing MFA-protected resources.
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        sessionRegistry.registerNewSession(request.getSession().getId(), auth.getPrincipal());

        if (hasMfa) {
            // Store remember-me preference so MfaService can issue the token after factor promotion
            if (rememberMe) {
                request.getSession(true).setAttribute(MfaService.SESSION_REMEMBER_ME, true);
            }
            userAPI.updateLastActive(email.toLowerCase());
            return new LoginResult(mustChange, true, methods, false);
        }

        // No MFA enrolled
        boolean mfaSetupRequired = mfaRequired && !hasMfa;
        if (rememberMe) {
            rememberMeServices.loginSuccess(request, response, auth);
        }
        userAPI.updateLastActive(email.toLowerCase());
        return new LoginResult(mustChange, false, java.util.List.of(), mfaSetupRequired);
    }

    /**
     * Ruft die Authentifizierungsdetails des aktuell angemeldeten Benutzers ab.
     *
     * @return AuthenticationUserDetails oder null wenn kein Benutzer authentifiziert ist
     */
    public AuthenticationUserDetails getUserDetailsFromSession() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticationUserDetails userDetails) {
            return userDetails;
        }
        return null;
    }

    /**
     * Ruft die Informationen des aktuell angemeldeten Benutzers ab.
     *
     * @return Optional mit UserDetailResponseDTO oder empty wenn kein Benutzer authentifiziert ist
     */
    public Optional<UserDetailResponseDTO> getUserMe() {
        var authDetails = getUserDetailsFromSession();
        if (authDetails == null) return Optional.empty();

        var user = userAPI.findByEmail(authDetails.getUsername());
        if (user.isEmpty()) return Optional.empty();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean mfaVerified = !mfaProperties.isRequired()
                || auth instanceof RememberMeAuthenticationToken
                || auth.getAuthorities().stream().anyMatch(a ->
                        MfaFactors.TOTP.equals(a.getAuthority())
                        || MfaFactors.WEBAUTHN.equals(a.getAuthority()));

        UserDTO userDTO = user.get();
        return Optional.of(new UserDetailResponseDTO(userDTO.firstname(), userDTO.lastname(), userDTO.email(), mfaVerified));
    }

    /**
     * Invalidiert alle Sessions eines bestimmten Benutzers.
     *
     * Diese Methode sucht alle Sessions des Benutzers in der SessionRegistry,
     * setzt deren Ablaufdatum auf sofort und entfernt alle Remember-Me Tokens.
     *
     * @param email Die E-Mail-Adresse des Benutzers
     */
    @Transactional
    public void invalidateUserSession(String email) {
        List<Object> principals = sessionRegistry.getAllPrincipals();
        for (Object principal : principals) {
            if (principal instanceof UserDetails user && user.getUsername().equalsIgnoreCase(email)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
        tokenRepository.removeUserTokens(email);
    }

    /**
     * Aktualisiert die Sessions eines bestimmten Benutzers durch Invalidierung.
     *
     * Diese Methode wird verwendet, um erzwungene Neu-Authentifizierung nach
     * Benutzerdetailänderungen zu bewirken.
     *
     * @param email Die E-Mail-Adresse des Benutzers
     */
    public void refreshUserSession(String email) {
        List<Object> principals = sessionRegistry.getAllPrincipals();
        for (Object principal : principals) {
            if (principal instanceof UserDetails user && user.getUsername().equalsIgnoreCase(email)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }

    /**
     * Löscht einen Cookie im Response durch Setzen der MaxAge auf 0.
     *
     * @param response Der HTTP-Response
     * @param name Der Name des zu löschenden Cookies
     * @param path Der Path des Cookies
     */
    private void clearCookie(HttpServletResponse response, String name, String path, boolean secure) {
        Cookie cookie = new Cookie(name, null);
        cookie.setPath(path.isEmpty() ? "/" : path);
        cookie.setMaxAge(0);
        cookie.setHttpOnly(true);
        cookie.setSecure(secure);
        response.addCookie(cookie);
    }
}