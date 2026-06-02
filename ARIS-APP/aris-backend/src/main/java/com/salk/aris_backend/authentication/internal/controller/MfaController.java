package com.salk.aris_backend.authentication.internal.controller;

import com.salk.aris_backend.authentication.internal.security.AuthenticationUserDetails;
import com.salk.aris_backend.authentication.internal.service.MfaService;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import com.salk.aris_backend.usermanagement.api.WebAuthnCredentialDTO;
import dev.samstevens.totp.exceptions.QrGenerationException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth/mfa")
@Tag(name = "MFA", description = "TOTP- und WebAuthn-Endpunkte für Multi-Faktor-Authentifizierung")
public class MfaController {

    private final MfaService mfaService;
    private final UserAPI userAPI;

    public MfaController(MfaService mfaService, UserAPI userAPI) {
        this.mfaService = mfaService;
        this.userAPI = userAPI;
    }

    // ================================================================ Helpers

    /**
     * Returns the user ID from the current SecurityContext authentication.
     * After Spring Security 7 migration the authentication is always present
     * (at minimum with FACTOR_PASSWORD) when the user reaches any MFA endpoint.
     */
    private Long resolveUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticationUserDetails u) {
            return u.getUserSecurityDetails().userId();
        }
        throw new AccessDeniedException("Not authenticated");
    }

    private String resolveEmail() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticationUserDetails u) {
            return u.getUsername();
        }
        throw new AccessDeniedException("Not authenticated");
    }

    // ================================================================ TOTP setup

    @Operation(summary = "TOTP-Setup starten",
               description = "Generiert ein neues TOTP-Secret und gibt QR-Code sowie Klartext-Secret zurück.")
    @PostMapping("/totp/setup")
    public ResponseEntity<Map<String, String>> startTotpSetup(HttpServletRequest request) {
        try {
            String email = resolveEmail();
            Map<String, String> result = mfaService.startTotpSetup(email, request);
            return ResponseEntity.ok(result);
        } catch (QrGenerationException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "QR code generation failed"));
        }
    }

    public record TotpVerifySetupRequest(@NotBlank @Size(min = 6, max = 8) String code) {}

    @Operation(summary = "TOTP-Setup bestätigen",
               description = "Verifiziert den ersten TOTP-Code, aktiviert TOTP und erteilt sofort FACTOR_TOTP.")
    @PostMapping("/totp/verify-setup")
    public ResponseEntity<Map<String, String>> confirmTotpSetup(
            @RequestBody TotpVerifySetupRequest dto,
            HttpServletRequest request,
            HttpServletResponse response) {
        try {
            String email = resolveEmail();
            mfaService.confirmTotpSetup(email, dto.code(), request, response);
            return ResponseEntity.ok(Map.of("message", "TOTP activated successfully"));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "TOTP-Status abrufen", description = "Gibt zurück, ob TOTP für den eingeloggten Benutzer aktiviert ist.")
    @GetMapping("/totp/status")
    public ResponseEntity<Map<String, Boolean>> getTotpStatus() {
        String email = resolveEmail();
        var secDetails = userAPI.getUserSecurityDetailsByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("User not found"));
        return ResponseEntity.ok(Map.of("totpEnabled", Boolean.TRUE.equals(secDetails.totpEnabled())));
    }

    @Operation(summary = "TOTP deaktivieren")
    @DeleteMapping("/totp")
    public ResponseEntity<Map<String, String>> disableTotp() {
        String email = resolveEmail();
        mfaService.disableTotp(email);
        return ResponseEntity.ok(Map.of("message", "TOTP disabled"));
    }

    // ================================================================ TOTP verification (login flow)

    public record TotpVerifyRequest(@NotBlank @Size(min = 6, max = 8) String code) {}

    @Operation(summary = "TOTP-Code verifizieren (MFA-Login)",
               description = "Verifiziert den TOTP-Code als zweiten Faktor und fügt FACTOR_TOTP zur Authentifizierung hinzu.")
    @PostMapping("/totp/verify")
    public ResponseEntity<Map<String, String>> verifyTotp(
            @RequestBody TotpVerifyRequest dto,
            HttpServletRequest request,
            HttpServletResponse response) {
        try {
            String email = resolveEmail();
            mfaService.verifyTotpLogin(email, dto.code(), request, response);
            return ResponseEntity.ok(Map.of("message", "MFA verified – login complete"));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ================================================================ WebAuthn registration

    @Operation(summary = "WebAuthn-Registrierung starten",
               description = "Erzeugt PublicKeyCredentialCreationOptions für navigator.credentials.create().")
    @PostMapping("/webauthn/register/start")
    public ResponseEntity<String> startWebAuthnRegistration(HttpServletRequest request) {
        Long userId = resolveUserId();
        String email = resolveEmail();
        String optionsJson = mfaService.startWebAuthnRegistration(userId, email, request);
        return ResponseEntity.ok(optionsJson);
    }

    public record WebAuthnRegisterFinishRequest(
            @NotBlank String response,
            @Size(max = 200) String deviceName) {}

    @Operation(summary = "WebAuthn-Registrierung abschließen",
               description = "Verifiziert navigator.credentials.create()-Antwort und speichert den Credential.")
    @PostMapping("/webauthn/register/finish")
    public ResponseEntity<?> finishWebAuthnRegistration(
            @RequestBody WebAuthnRegisterFinishRequest dto,
            HttpServletRequest request) {
        try {
            Long userId = resolveUserId();
            WebAuthnCredentialDTO saved = mfaService.finishWebAuthnRegistration(
                    userId, dto.response(), dto.deviceName(), request);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ================================================================ WebAuthn authentication (login flow)

    @Operation(summary = "WebAuthn-Authentifizierung starten",
               description = "Erzeugt PublicKeyCredentialRequestOptions für navigator.credentials.get().")
    @PostMapping("/webauthn/authenticate/start")
    public ResponseEntity<?> startWebAuthnAuthentication(HttpServletRequest request) {
        Long userId = resolveUserId();
        String optionsJson = mfaService.startWebAuthnAuthentication(userId, request);
        return ResponseEntity.ok(optionsJson);
    }

    public record WebAuthnAuthFinishRequest(@NotBlank String assertion) {}

    @Operation(summary = "WebAuthn-Authentifizierung abschließen",
               description = "Verifiziert navigator.credentials.get()-Antwort und fügt FACTOR_WEBAUTHN zur Authentifizierung hinzu.")
    @PostMapping("/webauthn/authenticate/finish")
    public ResponseEntity<Map<String, String>> finishWebAuthnAuthentication(
            @RequestBody WebAuthnAuthFinishRequest dto,
            HttpServletRequest request,
            HttpServletResponse response) {
        try {
            Long userId = resolveUserId();
            mfaService.finishWebAuthnAuthentication(userId, dto.assertion(), request, response);
            return ResponseEntity.ok(Map.of("message", "MFA verified – login complete"));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ================================================================ Credential management

    @Operation(summary = "Alle WebAuthn-Credentials des eingeloggten Benutzers abrufen")
    @GetMapping("/webauthn/credentials")
    public ResponseEntity<List<WebAuthnCredentialDTO>> listWebAuthnCredentials() {
        Long userId = resolveUserId();
        return ResponseEntity.ok(userAPI.getWebAuthnCredentials(userId));
    }

    @Operation(summary = "WebAuthn-Credential löschen")
    @DeleteMapping("/webauthn/credentials/{id}")
    public ResponseEntity<Map<String, String>> deleteWebAuthnCredential(@PathVariable Long id) {
        try {
            Long userId = resolveUserId();
            userAPI.deleteWebAuthnCredential(userId, id);
            return ResponseEntity.ok(Map.of("message", "Credential deleted"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
