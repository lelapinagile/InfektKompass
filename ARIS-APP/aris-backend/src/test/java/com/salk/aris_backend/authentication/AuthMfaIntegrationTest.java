package com.salk.aris_backend.authentication;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.salk.aris_backend.authentication.internal.security.MfaFactors;
import com.salk.aris_backend.authentication.internal.service.MfaService;
import com.salk.aris_backend.authentication.internal.service.TotpService;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import com.salk.aris_backend.usermanagement.api.UserSecurityDetailsDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for the Spring Security 7 MFA flow.
 *
 * <p>Tests are split into two nested classes:
 * <ul>
 *   <li>{@link WithMfaRequired} – {@code mfa.required=true}: verifies that the second
 *       factor is enforced on protected endpoints.</li>
 *   <li>{@link WithMfaOptional} – {@code mfa.required=false}: verifies that a plain
 *       password login grants full access without a second factor.</li>
 * </ul>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AuthMfaIntegrationTest.MfaProtectedEndpoint.class)
class AuthMfaIntegrationTest {

    /** Minimal test controller that requires the full MFA authorization path (/api/**). */
    @TestConfiguration
    @RestController
    static class MfaProtectedEndpoint {
        @GetMapping("/api/mfa-protected")
        ResponseEntity<String> mfaProtected() {
            return ResponseEntity.ok("ok");
        }
    }

    @Autowired MockMvc mockMvc;
    @Autowired TotpService totpService;
    @Autowired PasswordEncoder passwordEncoder;

    @MockitoBean UserAPI userAPI;
    @MockitoBean com.salk.aris_backend.email.api.EmailAPI emailAPI;

    static final String TEST_EMAIL    = "test@example.com";
    static final String TEST_PASSWORD = "password123";
    static final Long   TEST_USER_ID  = 1L;

    String encryptedTotpSecret;
    String plainTotpSecret;

    @BeforeEach
    void setUpSecrets() {
        plainTotpSecret     = totpService.generateSecret();
        encryptedTotpSecret = totpService.encrypt(plainTotpSecret);
    }

    // ================================================================ mfa.required=true

    @Nested
    @TestPropertySource(properties = "mfa.required=true")
    class WithMfaRequired {

        // ---- Test 1 --------------------------------------------------------

        @Test
        void loginWithMfaEnrolled_returnsMfaPending() throws Exception {
            stubUserWithTotp(false);

            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType("application/json")
                            .content(loginBody(false)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mfaPending").value(true))
                    .andExpect(jsonPath("$.mfaMethods[0]").value("TOTP"));
        }

        // ---- Test 2 --------------------------------------------------------

        @Test
        void mfaProtectedEndpoint_blockedWithOnlyPasswordFactor() throws Exception {
            MockHttpSession session = sessionWithPartialAuth(false);

            // 403: MfaAuthorizationManager denies (second factor missing, mfa.required=true)
            mockMvc.perform(get("/api/mfa-protected").session(session))
                    .andExpect(status().isForbidden());
        }

        // ---- Test 3 --------------------------------------------------------

        @Test
        void totpVerify_correctCode_promotesAndGrantsAccess() throws Exception {
            stubUserWithTotp(false);
            when(userAPI.getTotpSecret(TEST_EMAIL)).thenReturn(Optional.of(encryptedTotpSecret));

            MockHttpSession session = sessionWithPartialAuth(false);

            mockMvc.perform(post("/api/auth/mfa/totp/verify")
                            .with(csrf())
                            .session(session)
                            .contentType("application/json")
                            .content("{\"code\":\"" + currentTotpCode(plainTotpSecret) + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("MFA verified – login complete"));

            // Session now carries FACTOR_TOTP → mfa-protected endpoint accessible
            mockMvc.perform(get("/api/mfa-protected").session(session))
                    .andExpect(status().isOk());
        }

        // ---- Test 4 --------------------------------------------------------

        @Test
        void mustChangePassword_blocksEvenWithBothFactors() throws Exception {
            stubUserWithTotp(true);

            // Build session with full MFA but mustChangePassword=true
            MockHttpSession session = sessionWithFullAuth(true);

            // Protected endpoint: blocked by MustChangePasswordFilter
            mockMvc.perform(get("/api/mfa-protected").session(session))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error").value("PASSWORD_CHANGE_REQUIRED"));

            // Change-password endpoint remains accessible
            mockMvc.perform(get("/api/auth/csrf").session(session))
                    .andExpect(status().isOk());
        }

        // ---- Test 5 --------------------------------------------------------

        @Test
        void totpSetupAndVerifySetup_promotesAuthImmediately() throws Exception {
            stubUserWithNoMfa();
            when(userAPI.setTotpSecret(anyString(), anyString())).thenReturn(null);
            when(userAPI.enableTotp(anyString(), anyBoolean())).thenReturn(null);

            MockHttpSession session = sessionWithPartialAuth(false);

            // Start TOTP setup
            mockMvc.perform(post("/api/auth/mfa/totp/setup")
                            .with(csrf())
                            .session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.secret").exists());

            // Retrieve pending secret stored in session and generate valid code
            String pendingSecret = (String) session.getAttribute(
                    MfaService.SESSION_TOTP_PENDING_SECRET);
            String code = currentTotpCode(pendingSecret);

            // Confirm setup → promoteWithFactor(FACTOR_TOTP) called internally
            mockMvc.perform(post("/api/auth/mfa/totp/verify-setup")
                            .with(csrf())
                            .session(session)
                            .contentType("application/json")
                            .content("{\"code\":\"" + code + "\"}"))
                    .andExpect(status().isOk());

            // Session must now carry FACTOR_TOTP → protected endpoint accessible
            mockMvc.perform(get("/api/mfa-protected").session(session))
                    .andExpect(status().isOk());
        }
    }

    // ================================================================ mfa.required=false

    @Nested
    @TestPropertySource(properties = "mfa.required=false")
    class WithMfaOptional {

        // ---- Test 6 --------------------------------------------------------

        @Test
        void loginWithoutMfa_grantsFullAccessImmediately() throws Exception {
            stubUserWithNoMfa();

            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType("application/json")
                            .content(loginBody(false)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mfaPending").value(false));

            // Even without a second factor the protected endpoint is accessible
            // (mfa.required=false → MfaAuthorizationManager always grants)
            MockHttpSession session = sessionWithPartialAuth(false);
            mockMvc.perform(get("/api/mfa-protected").session(session))
                    .andExpect(status().isOk());
        }
    }

    // ================================================================ Shared helpers

    void stubUserWithTotp(boolean mustChangePassword) {
        UserSecurityDetailsDTO details = new UserSecurityDetailsDTO(
                TEST_USER_ID, TEST_EMAIL,
                passwordEncoder.encode(TEST_PASSWORD),
                true, mustChangePassword, true, false, false, Set.of()
        );
        when(userAPI.getUserSecurityDetailsByEmail(TEST_EMAIL)).thenReturn(Optional.of(details));
        when(userAPI.getWebAuthnCredentials(TEST_USER_ID)).thenReturn(List.of());
        when(userAPI.hasWebAuthnCredentials(TEST_USER_ID)).thenReturn(false);
        doNothing().when(userAPI).updateLastActive(anyString());
    }

    void stubUserWithNoMfa() {
        UserSecurityDetailsDTO details = new UserSecurityDetailsDTO(
                TEST_USER_ID, TEST_EMAIL,
                passwordEncoder.encode(TEST_PASSWORD),
                true, false, false, false, false, Set.of()
        );
        when(userAPI.getUserSecurityDetailsByEmail(TEST_EMAIL)).thenReturn(Optional.of(details));
        when(userAPI.getWebAuthnCredentials(TEST_USER_ID)).thenReturn(List.of());
        when(userAPI.hasWebAuthnCredentials(TEST_USER_ID)).thenReturn(false);
        doNothing().when(userAPI).updateLastActive(anyString());
    }

    /** Session carrying FACTOR_PASSWORD only (state after password login, before second factor). */
    MockHttpSession sessionWithPartialAuth(boolean mustChangePassword) {
        return buildSession(
                List.of("ROLE_USER", "FACTOR_PASSWORD"),
                mustChangePassword
        );
    }

    /** Session carrying both FACTOR_PASSWORD and FACTOR_TOTP (fully MFA-authenticated). */
    MockHttpSession sessionWithFullAuth(boolean mustChangePassword) {
        return buildSession(
                List.of("ROLE_USER", "FACTOR_PASSWORD", MfaFactors.TOTP),
                mustChangePassword
        );
    }

    private MockHttpSession buildSession(List<String> authorityStrings, boolean mustChangePassword) {
        UserSecurityDetailsDTO details = new UserSecurityDetailsDTO(
                TEST_USER_ID, TEST_EMAIL,
                passwordEncoder.encode(TEST_PASSWORD),
                true, mustChangePassword, false, false, false, Set.of()
        );
        var principal = new com.salk.aris_backend.authentication.internal.security
                .AuthenticationUserDetails(details);
        var authorities = authorityStrings.stream()
                .<org.springframework.security.core.GrantedAuthority>map(SimpleGrantedAuthority::new)
                .toList();
        var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);

        var secCtx = new SecurityContextImpl(auth);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, secCtx);
        return session;
    }

    static String loginBody(boolean rememberMe) {
        return "{\"email\":\"" + TEST_EMAIL + "\","
                + "\"password\":\"" + TEST_PASSWORD + "\","
                + "\"rememberMe\":" + rememberMe + "}";
    }

    /** Generates the current valid TOTP code for the given secret. */
    static String currentTotpCode(String secret) {
        try {
            long period = System.currentTimeMillis() / 1000 / 30;
            return new dev.samstevens.totp.code.DefaultCodeGenerator().generate(secret, period);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate TOTP code", e);
        }
    }
}
