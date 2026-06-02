package com.salk.aris_backend.authentication.internal.service;

import com.salk.aris_backend.usermanagement.api.UserAPI;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.rememberme.CookieTheftException;
import org.springframework.security.web.authentication.rememberme.InvalidCookieException;
import org.springframework.security.web.authentication.rememberme.PersistentRememberMeToken;
import org.springframework.security.web.authentication.rememberme.PersistentTokenBasedRememberMeServices;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.security.web.authentication.rememberme.RememberMeAuthenticationException;

import java.util.Arrays;
import java.util.Date;

/**
 * RestPersistentTokenRememberMeServices verwaltet persistente Remember-Me Authentifizierung.
 *
 * Dieser Service erweitert Spring Security's PersistentTokenBasedRememberMeServices und
 * bietet spezielle Behandlung für Race-Condition-Szenarien bei gleichzeitigen Anfragen.
 *
 *
 * - Token-Rotation bei jedem erfolgreichen Auto-Login
 * - Robuste Behandlung von Racebedingungen (Token wurde gerade rotiert)
 * - Schutz vor Token-Diebstahl durch Erkennung von Mismatches
 * - Automatische Aktualisierung der Last-Active Zeitstempel
 */
public class RestPersistentTokenRememberMeServices extends PersistentTokenBasedRememberMeServices {

    private static final Logger logger = LoggerFactory.getLogger(RestPersistentTokenRememberMeServices.class);
    private final PersistentTokenRepository tokenRepository;
    private final UserAPI userAPI;

    public RestPersistentTokenRememberMeServices(String key, UserDetailsService userDetailsService, PersistentTokenRepository tokenRepository, UserAPI userAPI) {
        super(key, userDetailsService, tokenRepository);
        this.tokenRepository = tokenRepository;
        this.userAPI = userAPI;
    }

    /**
     * Gibt immer true zurück um zu sicherstellen, dass der Cookie überprüft wird,
     * wenn der Benutzer nicht in der Session vorhanden ist.
     *
     * Dies ermöglicht es, dass Remember-Me Tokens auch dann funktionieren, wenn
     * die Session abgelaufen ist.
     *
     * @param request Der HTTP-Request
     * @param parameter Der Parameter-Name (wird ignoriert)
     * @return Immer true
     */
    @Override
    protected boolean rememberMeRequested(HttpServletRequest request, String parameter) {
        return true;
    }

    /**
     * Verarbeitet den Auto-Login Cookie und behebt potenzielle Racebedingungen.
     *
     * Diese Methode überschreibt die Parent-Logik vollständig, um Racebedingungen
     * zu handhaben, OHNE den Token sofort zu löschen.
     *
     * Logik:
     * 1. Validierung: Token muss aus 2 Teilen bestehen (Series + Token)
     * 2. DB-Abruf: Token wird aus der Datenbank abgerufen
     * 3. Mismatch-Handling:
     *    - Wenn Token gerade rotiert wurde (< 30 Sekunden): Benutzer retten
     *    - Wenn Token alt ist: Potenzieller Diebstahl -> Token löschen
     * 4. Expiry-Check: Token-Gültigkeit prüfen
     * 5. Token-Rotation: Neuer Token wird generiert und Cookie aktualisiert
     *
     * @param cookieTokens Array mit [Series, Token]
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     * @return Die UserDetails des angemeldeten Benutzers
     * @throws InvalidCookieException wenn Cookie falsch formatiert ist
     * @throws RememberMeAuthenticationException wenn Token nicht gefunden oder abgelaufen ist
     * @throws CookieTheftException wenn Diebstahl erkannt wird
     */
    @Override
    protected UserDetails processAutoLoginCookie(String[] cookieTokens, HttpServletRequest request, HttpServletResponse response) {

        if (cookieTokens.length != 2) {
            throw new InvalidCookieException("Cookie token did not contain 2 tokens, but contained '" + Arrays.asList(cookieTokens) + "'");
        }

        final String presentedSeries = cookieTokens[0];
        final String presentedToken = cookieTokens[1];

        PersistentRememberMeToken token = tokenRepository.getTokenForSeries(presentedSeries);

        if (token == null) {
            throw new RememberMeAuthenticationException("No persistent token found for series id: " + presentedSeries);
        }

        if (!presentedToken.equals(token.getTokenValue())) {

            long diff = System.currentTimeMillis() - token.getDate().getTime();

            // Handle concurrent request (token rotated recently)
            if (diff < 30000) {
                logger.info("✅ Rescuing session for user: {} (Token rotated {}ms ago - Concurrent Request)", token.getUsername(), diff);

                userAPI.updateLastActive(token.getUsername());
                return getUserDetailsService().loadUserByUsername(token.getUsername());
            }

            // Potential theft - wipe tokens
            tokenRepository.removeUserTokens(token.getUsername());
            throw new CookieTheftException("Invalid remember-me token (Series/Token mismatch) - Potential Theft!");
        }

        if (token.getDate().getTime() + getTokenValiditySeconds() * 1000L < System.currentTimeMillis()) {
            throw new RememberMeAuthenticationException("Remember-me login has expired");
        }

        if (logger.isDebugEnabled()) {
            logger.debug("Refreshing persistent login token for user '{}', series '{}'", token.getUsername(), token.getSeries());
        }

        PersistentRememberMeToken newToken = new PersistentRememberMeToken(
                token.getUsername(), token.getSeries(), generateTokenData(), new Date());

        try {
            tokenRepository.updateToken(newToken.getSeries(), newToken.getTokenValue(), newToken.getDate());
            setCookie(new String[] { newToken.getSeries(), newToken.getTokenValue() }, getTokenValiditySeconds(), request, response);

        } catch (Exception e) {
            logger.error("Failed to update token: ", e);
            throw new RememberMeAuthenticationException("Autologin failed due to data access problem");
        }

        userAPI.updateLastActive(token.getUsername());
        return getUserDetailsService().loadUserByUsername(token.getUsername());
    }

    /**
     * Überschreibt Logout um automatisches Token-Cleanup zu verhindern.
     *
     * Dieses Service lässt Tokens am Leben um die Remember-Me Funktionalität über
     * refreshUserSession hinweg zu unterstützen. Manuelle Logouts werden durch
     * AuthenticationService.invalidateUserSession behandelt.
     *
     * @param request Der HTTP-Request
     * @param response Der HTTP-Response
     * @param authentication Die Authentication zum Logout
     */
    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        // Skip automatic cleanup to support refreshUserSession via Remember-Me
        // Manual logouts are handled by AuthenticationService.invalidateUserSession
    }
}