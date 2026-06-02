package com.salk.aris_backend.usermanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.usermanagement.api.UserSecurityDetailsDTO;
import com.salk.aris_backend.usermanagement.api.UserUpdateInfoCommand;
import com.salk.aris_backend.usermanagement.api.UserUpdateEmailCommand;
import com.salk.aris_backend.usermanagement.api.UserUpdateStatusCommand;
import com.salk.aris_backend.usermanagement.api.UserPageRequest;
import com.salk.aris_backend.usermanagement.api.UserResponse;
import com.salk.aris_backend.usermanagement.api.UserRolePageRequest;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.entity.User;
import com.salk.aris_backend.usermanagement.internal.entity.UserRole;
import com.salk.aris_backend.usermanagement.internal.mapper.UserMapper;
import com.salk.aris_backend.usermanagement.internal.service.UserRoleService;
import com.salk.aris_backend.usermanagement.internal.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Benutzerverwaltung", description = "CRUD-Operationen für Benutzer sowie Rollen- und Berechtigungszuweisung")
public class UserController {

    private final UserService userService;
    private final UserRoleService userRoleService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserRoleService userRoleService, UserMapper userMapper) {
        this.userService = userService;
        this.userRoleService = userRoleService;
        this.userMapper = userMapper;
    }

    // ----------------------------------------
    // UPDATE USER INFO (firstname, lastname)
    // ----------------------------------------
    @Operation(summary = "Benutzerinfo aktualisieren", description = "Aktualisiert Vor- und Nachname eines Benutzers.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Benutzer erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PutMapping("/{id}/info")
    @AuthorityDefinitions.CanUserUpdateInfo
    public ResponseEntity<UserResponse> updateUserInfo(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody UserUpdateInfoCommand dto,
            @AuthenticationPrincipal(expression = "userSecurityDetails") UserSecurityDetailsDTO currentUser) {
        Long requestingUserId = currentUser.userId();
        User updated = userService.updateUserInfo(id, dto, requestingUserId);
        return ResponseEntity.ok(userMapper.toResponse(updated));
    }

    // ----------------------------------------
    // UPDATE USER EMAIL
    // ----------------------------------------
    @Operation(summary = "E-Mail-Adresse aktualisieren", description = "Ändert die E-Mail-Adresse eines Benutzers.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "E-Mail erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PutMapping("/{id}/email")
    @AuthorityDefinitions.CanUserUpdateEmail
    public ResponseEntity<UserResponse> updateUserEmail(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody UserUpdateEmailCommand dto,
            @AuthenticationPrincipal(expression = "userSecurityDetails") UserSecurityDetailsDTO currentUser) {
        Long requestingUserId = currentUser.userId();
        User updated = userService.updateUserEmail(id, dto, requestingUserId);
        return ResponseEntity.ok(userMapper.toResponse(updated));
    }

    // ----------------------------------------
    // UPDATE USER STATUS (isEnabled)
    // ----------------------------------------
    @Operation(summary = "Benutzerstatus aktualisieren", description = "Aktiviert oder deaktiviert einen Benutzer.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PutMapping("/{id}/status")
    @AuthorityDefinitions.CanUserEnable
    public ResponseEntity<UserResponse> updateUserStatus(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody UserUpdateStatusCommand dto,
            @AuthenticationPrincipal(expression = "userSecurityDetails") UserSecurityDetailsDTO currentUser) {
        Long requestingUserId = currentUser.userId();
        User updated = userService.updateUserStatus(id, dto, requestingUserId);
        return ResponseEntity.ok(userMapper.toResponse(updated));
    }

    // ----------------------------------------
    // DELETE USER
    // ----------------------------------------
    @Operation(summary = "Benutzer löschen", description = "Löscht einen Benutzer anhand seiner ID.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Benutzer erfolgreich gelöscht"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanUserDelete
    public ResponseEntity<Void> deleteUser(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // ----------------------------------------
    // GET USER BY ID
    // ----------------------------------------
    @Operation(summary = "Benutzer nach ID abrufen", description = "Gibt einen einzelnen Benutzer anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Benutzer gefunden"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanUserRead
    public ResponseEntity<UserResponse> getUser(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long id) {
        return userService.getUserById(id)
                .map(user -> ResponseEntity.ok(userMapper.toResponse(user)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ----------------------------------------
    // GET ALL USERS
    // ----------------------------------------
    @Operation(summary = "Alle Benutzer abrufen", description = "Gibt eine Liste aller Benutzer zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanUserRead
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = userService.getAllUsers().stream()
                .map(userMapper::toResponse).toList();
        return ResponseEntity.ok(users);
    }

    // ----------------------------------------
    // SEARCH USERS (INTERNAL)
    // ----------------------------------------

    @Operation(summary = "Benutzer suchen (paginiert)", description = "Durchsucht Benutzer nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<UserResponse>> searchUsers(@RequestBody UserPageRequest request) {
        return ResponseEntity.ok(userService.getPagedList(request));
    }

    @Operation(summary = "Benutzer suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUserRead
    public ResponseEntity<PagedResponse<UserResponse>> getUserPage(@RequestBody UserPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(userService.getPageForController(request)));
    }

    @Operation(summary = "Seitenanzahl für Benutzersuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody UserPageRequest request) {
        return ResponseEntity.ok(Map.of("pageCount", userService.getPageCount(request)));
    }

    // ----------------------------------------
    // USER-ROLE SEARCH & PAGINATION (INTERNAL)
    // ----------------------------------------

    @Operation(summary = "Benutzer-Rollen suchen (paginiert)", description = "Durchsucht Benutzer-Rollen-Zuordnungen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/userroles/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<UserRole>> searchUserRoles(@RequestBody UserRolePageRequest request) {
        return ResponseEntity.ok(userRoleService.getPagedList(request));
    }

    @Operation(summary = "Benutzer-Rollen suchen (mit Pagination-Metadaten)", description = "Wie /userroles/search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/userroles/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<UserRole>> getUserRolePage(@RequestBody UserRolePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(userRoleService.getPageForController(request)));
    }

    @Operation(summary = "Seitenanzahl für Benutzer-Rollen-Suche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Benutzer-Rollen-Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/userroles/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getUserRolePageCount(@RequestBody UserRolePageRequest request) {
        return ResponseEntity.ok(Map.of("pageCount", userRoleService.getPageCount(request)));
    }

    // ----------------------------------------
    // ROLE MANAGEMENT
    // ----------------------------------------

    @Operation(summary = "Rolle einem Benutzer zuweisen", description = "Weist dem Benutzer eine Rolle zu.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Rolle erfolgreich zugewiesen"),
        @ApiResponse(responseCode = "404", description = "Benutzer oder Rolle nicht gefunden")
    })
    @PostMapping("/{userId}/roles/{roleId}")
    @AuthorityDefinitions.CanUserAssignRole
    public ResponseEntity<UserRole> assignRole(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId,
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long roleId,
            @Parameter(description = "ID des Benutzers, der die Rolle vergibt (optional)") @RequestParam(required = false) Long grantedFrom) {
        UserRole userRole = userRoleService.assignRole(userId, roleId, grantedFrom);
        return new ResponseEntity<>(userRole, HttpStatus.CREATED);
    }

    @Operation(summary = "Rolle von Benutzer entfernen", description = "Entzieht dem Benutzer die angegebene Rolle.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Rolle erfolgreich entfernt"),
        @ApiResponse(responseCode = "404", description = "Benutzer oder Rolle nicht gefunden")
    })
    @DeleteMapping("/{userId}/roles/{roleId}")
    @AuthorityDefinitions.CanUserAssignRole
    public ResponseEntity<Void> removeRole(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId,
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long roleId) {
        userRoleService.revokeRole(userId, roleId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Rollen eines Benutzers abrufen", description = "Gibt alle einem Benutzer zugewiesenen Rollen zurück.")
    @ApiResponse(responseCode = "200", description = "Rollen erfolgreich abgerufen")
    @GetMapping("/{userId}/roles")
    @AuthorityDefinitions.CanRoleRead
    public ResponseEntity<List<UserRole>> getUserRoles(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId) {
        List<UserRole> roles = userRoleService.getRolesByUser(userId);
        return ResponseEntity.ok(roles);
    }

    @Operation(summary = "Berechtigungen eines Benutzers abrufen", description = "Gibt alle Berechtigungen zurück, die dem Benutzer über seine Rollen erteilt wurden.")
    @ApiResponse(responseCode = "200", description = "Berechtigungen erfolgreich abgerufen")
    @GetMapping("/{userId}/permissions")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Set<Permission>> getUserPermissions(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId) {
        Set<Permission> permissions = userService.getUserPermissions(userId);
        return ResponseEntity.ok(permissions);
    }

    // ----------------------------------------
    // UPDATE LAST ACTIVE (INTERNAL)
    // ----------------------------------------
    @Operation(summary = "Letzten Aktivitätszeitpunkt aktualisieren", description = "Setzt den 'last active'-Zeitstempel des Benutzers auf den aktuellen Zeitpunkt.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Zeitstempel erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Benutzer nicht gefunden")
    })
    @PostMapping("/{userId}/last-active")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<UserResponse> updateLastActive(
            @Parameter(description = "Benutzer-ID", required = true) @PathVariable Long userId) {
        User user = userService.getUserById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId));
        userService.updateLastActive(user);
        return ResponseEntity.ok(userMapper.toResponse(user));
    }
}
