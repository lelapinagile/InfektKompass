package com.salk.aris_backend.authentication.internal.controller;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import com.salk.aris_backend.authentication.internal.DTO.AdminCreateUserRequestDTO;
import com.salk.aris_backend.authentication.internal.DTO.ChangePasswordRequestDTO;
import com.salk.aris_backend.authentication.internal.DTO.LoginRequestDTO;
import com.salk.aris_backend.authentication.internal.DTO.MagicLoginRequestDTO;
import com.salk.aris_backend.authentication.internal.DTO.UserDetailResponseDTO;
import com.salk.aris_backend.authentication.internal.service.AuthenticationService;
import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.usermanagement.api.UserAPI;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentifizierung", description = "Endpunkte für Login, Logout, Magic-Link-Anmeldung, Passwortänderung und CSRF-Token")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AuthenticationService authenticationService;
    private final UserAPI userAPI;

    // Rate limiter: 10 attempts per IP per minute
    private final ConcurrentHashMap<String, Bucket> loginBuckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Bucket> magicLoginBuckets = new ConcurrentHashMap<>();

    public AuthController(AuthenticationManager authenticationManager,
                          AuthenticationService authenticationService,
                          UserAPI userAPI) {
        this.authenticationManager = authenticationManager;
        this.authenticationService = authenticationService;
        this.userAPI = userAPI;
    }

    public record AuthResponseDTO(String message) {}
    public record AuthErrorResponseDTO(String message, String error) {}
    public record InviteLinkResponseDTO(String magicLink) {}
    public record LoginResponseDTO(String message,
                                   boolean requiresPasswordChange,
                                   boolean mfaPending,
                                   java.util.List<String> mfaMethods,
                                   boolean mfaSetupRequired) {
        /** Convenience constructor for non-MFA paths. */
        public LoginResponseDTO(String message, boolean requiresPasswordChange) {
            this(message, requiresPasswordChange, false, java.util.List.of(), false);
        }
    }

    // ----------------------------------------------------------------
    // ADMIN – CREATE USER (via email)
    // ----------------------------------------------------------------
    @Operation(summary = "Neuen Benutzer erstellen und Magic-Link per E-Mail senden (Admin)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Benutzer erstellt, Magic-Link versandt"),
        @ApiResponse(responseCode = "409", description = "E-Mail-Adresse bereits vergeben")
    })
    @PostMapping("/users/email")
    @AuthorityDefinitions.CanUserResetPass
    public ResponseEntity<?> createUserAndSendEmail(@Valid @RequestBody AdminCreateUserRequestDTO dto) {
        if (userAPI.findByEmail(dto.email().toLowerCase()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new AuthResponseDTO("Email already in use"));
        }
        var created = authenticationService.createUserAndSendEmail(
                dto.firstname(), dto.lastname(), dto.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ----------------------------------------------------------------
    // ADMIN – CREATE USER (via copyable link)
    // ----------------------------------------------------------------
    @Operation(summary = "Neuen Benutzer erstellen und Magic-Link zurückgeben (Admin)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Benutzer erstellt, Magic-Link im Response"),
        @ApiResponse(responseCode = "409", description = "E-Mail-Adresse bereits vergeben")
    })
    @PostMapping("/users/invite-link")
    @AuthorityDefinitions.CanUserResetPass
    public ResponseEntity<?> createUserAndGetLink(@Valid @RequestBody AdminCreateUserRequestDTO dto) {
        if (userAPI.findByEmail(dto.email().toLowerCase()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new AuthResponseDTO("Email already in use"));
        }
        String link = authenticationService.createUserAndGetLink(
                dto.firstname(), dto.lastname(), dto.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(new InviteLinkResponseDTO(link));
    }

    // ----------------------------------------------------------------
    // ADMIN – REINVITE USER (via email)
    // ----------------------------------------------------------------
    @Operation(summary = "Benutzer erneut einladen – Magic-Link per E-Mail (Admin)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Magic-Link versandt"),
        @ApiResponse(responseCode = "400", description = "Benutzer hat bereits die Registrierung abgeschlossen"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PostMapping("/users/{id}/reinvite/email")
    @AuthorityDefinitions.CanUserResetPass
    public ResponseEntity<AuthResponseDTO> reinviteUserByEmail(@PathVariable Long id) {
        var userDTO = userAPI.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("User not found: " + id));
        if (Boolean.TRUE.equals(userDTO.completedSignup())) {
            return ResponseEntity.badRequest()
                    .body(new AuthResponseDTO("User has already completed signup"));
        }
        authenticationService.reinviteUserByEmail(userDTO.email(), userDTO.firstname(), userDTO.lastname());
        return ResponseEntity.ok(new AuthResponseDTO("Invitation resent via email."));
    }

    // ----------------------------------------------------------------
    // ADMIN – REINVITE USER (via copyable link)
    // ----------------------------------------------------------------
    @Operation(summary = "Benutzer erneut einladen – Magic-Link zurückgeben (Admin)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Magic-Link im Response"),
        @ApiResponse(responseCode = "400", description = "Benutzer hat bereits die Registrierung abgeschlossen"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PostMapping("/users/{id}/reinvite/link")
    @AuthorityDefinitions.CanUserResetPass
    public ResponseEntity<?> reinviteUserGetLink(@PathVariable Long id) {
        var userDTO = userAPI.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("User not found: " + id));
        if (Boolean.TRUE.equals(userDTO.completedSignup())) {
            return ResponseEntity.badRequest()
                    .body(new AuthResponseDTO("User has already completed signup"));
        }
        String link = authenticationService.reinviteUserGetLink(userDTO.email());
        return ResponseEntity.ok(new InviteLinkResponseDTO(link));
    }

    // ----------------------------------------------------------------
    // ADMIN – RESET PASSWORD (via email)
    // ----------------------------------------------------------------
    @Operation(summary = "Passwort zurücksetzen – Magic-Link per E-Mail (Admin)",
               description = "Generiert einen neuen Magic-Link, invalidiert die Session und sendet die Reset-E-Mail.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Magic-Link versandt"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PostMapping("/users/{id}/reset-password/email")
    @AuthorityDefinitions.CanUserResetPass
    public ResponseEntity<AuthResponseDTO> resetPasswordByEmail(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id) {
        var userDTO = userAPI.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("User not found: " + id));
        authenticationService.resetPasswordWithMagicLink(
                userDTO.email(), userDTO.firstname(), userDTO.lastname());
        return ResponseEntity.ok(new AuthResponseDTO("Password reset initiated. Magic link sent."));
    }

    // ----------------------------------------------------------------
    // ADMIN – RESET PASSWORD (via copyable link)
    // ----------------------------------------------------------------
    @Operation(summary = "Passwort zurücksetzen – Magic-Link zurückgeben (Admin)",
               description = "Generiert einen neuen Magic-Link, invalidiert die Session und gibt den Link zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Magic-Link im Response"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PostMapping("/users/{id}/reset-password/link")
    @AuthorityDefinitions.CanUserResetPass
    public ResponseEntity<InviteLinkResponseDTO> resetPasswordGetLink(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id) {
        var userDTO = userAPI.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("User not found: " + id));
        String link = authenticationService.resetPasswordGetLink(userDTO.email());
        return ResponseEntity.ok(new InviteLinkResponseDTO(link));
    }

    // ----------------------------------------------------------------
    // LOGIN
    // ----------------------------------------------------------------
    @Operation(summary = "Benutzer einloggen",
               description = "Authentifiziert den Benutzer mit E-Mail und Passwort.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login erfolgreich"),
        @ApiResponse(responseCode = "401", description = "Ungültige Anmeldedaten")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO loginRequestDto,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String clientIp = getClientIp(httpRequest);
        Bucket bucket = loginBuckets.computeIfAbsent(clientIp, this::newBucket);

        if (!bucket.tryConsume(1)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new LoginResponseDTO("Too many login attempts. Please try again later.", false));
        }

        try {
            var result = authenticationService.login(
                    loginRequestDto.email(),
                    loginRequestDto.password(),
                    loginRequestDto.rememberMe(),
                    httpRequest,
                    httpResponse
            );
            return ResponseEntity.ok(new LoginResponseDTO(
                    "Login successful",
                    result.requiresPasswordChange(),
                    result.mfaPending(),
                    result.activeMfaMethods(),
                    result.mfaSetupRequired()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponseDTO("Invalid credentials", false));
        }
    }

    // ----------------------------------------------------------------
    // MAGIC LOGIN
    // ----------------------------------------------------------------
    @Operation(summary = "Einmaliger Magic-Link Login",
               description = "Löst einen Magic-Link ein. Token kommt aus der URL, E-Mail wird manuell vom Benutzer eingegeben.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login erfolgreich – Passwortänderung erforderlich"),
        @ApiResponse(responseCode = "400", description = "Ungültiger oder abgelaufener Token"),
        @ApiResponse(responseCode = "429", description = "Zu viele Versuche – bitte warten")
    })
    @PostMapping("/magic-login")
    public ResponseEntity<LoginResponseDTO> magicLogin(
            @Valid @RequestBody MagicLoginRequestDTO dto,
            HttpServletRequest request,
            HttpServletResponse response) {

        String clientIp = getClientIp(request);
        Bucket bucket = magicLoginBuckets.computeIfAbsent(clientIp, this::newBucket);

        if (!bucket.tryConsume(1)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new LoginResponseDTO("Too many attempts. Please try again later.", false));
        }

        try {
            boolean mustChange = authenticationService.magicLogin(dto.token(), dto.email(), request, response);
            return ResponseEntity.ok(new LoginResponseDTO("Login successful", mustChange));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new LoginResponseDTO("Invalid or expired magic link", false));
        }
    }

    // ----------------------------------------------------------------
    // CHANGE PASSWORD
    // ----------------------------------------------------------------
    @Operation(summary = "Passwort ändern",
               description = "Setzt ein neues Passwort für den eingeloggten Benutzer. Löscht das mustChangePassword-Flag.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Passwort erfolgreich geändert"),
        @ApiResponse(responseCode = "401", description = "Nicht eingeloggt")
    })
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @Valid @RequestBody ChangePasswordRequestDTO dto,
            HttpServletRequest request,
            HttpServletResponse response) {
        try {
            authenticationService.changePassword(dto.newPassword(), request, response);
            return ResponseEntity.ok(new AuthResponseDTO("Password changed successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new AuthErrorResponseDTO("Password change failed", e.getMessage()));
        }
    }

    // ----------------------------------------------------------------
    // LOGOUT
    // ----------------------------------------------------------------
    @Operation(summary = "Benutzer ausloggen")
    @ApiResponse(responseCode = "200", description = "Logout erfolgreich")
    @PostMapping("/logout")
    public ResponseEntity<AuthResponseDTO> logout(HttpServletRequest request, HttpServletResponse response) {
        authenticationService.clearSession(request, response);
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(new AuthResponseDTO("Logout successful"));
    }

    // ----------------------------------------------------------------
    // ME
    // ----------------------------------------------------------------
    @Operation(summary = "Berechtigungen des eingeloggten Benutzers")
    @GetMapping("/me/permissions")
    public ResponseEntity<Set<String>> mePermissions(HttpServletRequest request) {
        var details = authenticationService.getUserDetailsFromSession();
        if (details == null || details.getUserSecurityDetails() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
        if (Boolean.TRUE.equals(details.getUserSecurityDetails().isRootAdmin())) {
            return ResponseEntity.ok(new java.util.HashSet<>(AuthorityDefinitions.getAllAuthorities()));
        }
        if (details.getUserSecurityDetails().permissions() != null) {
            return ResponseEntity.ok(details.getUserSecurityDetails().permissions());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    @Operation(summary = "Profil des eingeloggten Benutzers")
    @GetMapping("/me")
    public ResponseEntity<UserDetailResponseDTO> me(HttpServletRequest request) {
        var userDetailDTO = authenticationService.getUserMe();
        return ResponseEntity.of(userDetailDTO);
    }

    // ----------------------------------------------------------------
    // CSRF
    // ----------------------------------------------------------------
    @Operation(summary = "CSRF-Token abrufen")
    @GetMapping("/csrf")
    public CsrfToken csrf(HttpServletRequest request) {
        return (CsrfToken) request.getAttribute(CsrfToken.class.getName());
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------
    private Bucket newBucket(String ip) {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(10)
                        .refillIntervally(10, Duration.ofMinutes(1))
                        .build())
                .build();
    }

    private String getClientIp(HttpServletRequest request) {
        // ForwardedHeaderFilter (registered at HIGHEST_PRECEDENCE) rewrites the request
        // to reflect the real client IP; getRemoteAddr() is already correct here.
        // Reading X-Forwarded-For directly would allow any client to spoof their IP
        // and bypass the rate limiter.
        return request.getRemoteAddr();
    }
}
