package com.salk.aris_backend.usermanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.usermanagement.api.RolePageRequest;
import com.salk.aris_backend.usermanagement.api.RoleResponse;
import com.salk.aris_backend.usermanagement.internal.entity.Role;
import com.salk.aris_backend.usermanagement.internal.mapper.RoleMapper;
import com.salk.aris_backend.usermanagement.internal.service.RolePermissionService;
import com.salk.aris_backend.usermanagement.internal.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/roles")
@Tag(name = "Rollenverwaltung", description = "CRUD-Operationen für Rollen sowie Berechtigungszuweisung zu Rollen")
public class RoleController {

    private final RoleService roleService;
    private final RolePermissionService rolePermissionService;
    private final RoleMapper roleMapper;

    public RoleController(RoleService roleService, RolePermissionService rolePermissionService, RoleMapper roleMapper) {
        this.roleService = roleService;
        this.rolePermissionService = rolePermissionService;
        this.roleMapper = roleMapper;
    }

    @Operation(summary = "Alle Rollen abrufen", description = "Gibt eine Liste aller vorhandenen Rollen zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanRoleRead
    public ResponseEntity<List<RoleResponse>> getAllRoles() {
        List<RoleResponse> roles = roleService.getAllRoles().stream()
                .map(roleMapper::toResponse).toList();
        return ResponseEntity.ok(roles);
    }

    @Operation(summary = "Rolle nach ID abrufen", description = "Gibt eine einzelne Rolle anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Rolle gefunden"),
        @ApiResponse(responseCode = "404", description = "Rolle nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanRoleRead
    public ResponseEntity<RoleResponse> getRoleById(
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long id) {
        Optional<Role> role = roleService.getRoleById(id);
        return role.map(r -> ResponseEntity.ok(roleMapper.toResponse(r)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // ---------------- SEARCH & PAGINATION (INTERNAL) ----------------

    @Operation(summary = "Rollen suchen (paginiert)", description = "Durchsucht Rollen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<RoleResponse>> searchRoles(@RequestBody RolePageRequest request) {
        return ResponseEntity.ok(roleService.getPagedList(request));
    }

    @Operation(summary = "Rollen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanRoleRead
    public ResponseEntity<PagedResponse<RoleResponse>> getRolePage(@RequestBody RolePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(roleService.getPageForController(request)));
    }

    @Operation(summary = "Seitenanzahl für Rollensuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Rollensuche zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody RolePageRequest request) {
        return ResponseEntity.ok(Map.of("pageCount", roleService.getPageCount(request)));
    }

    // ---------------- CRUD ----------------

    @Operation(summary = "Neue Rolle erstellen", description = "Erstellt eine neue Rolle mit Name und Beschreibung.")
    @ApiResponse(responseCode = "201", description = "Rolle erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanRoleCreate
    public ResponseEntity<RoleResponse> createRole(@Valid @RequestBody Role role) {
        role.setRoleId(null);
        Role savedRole = roleService.createRole(role);
        return ResponseEntity.status(HttpStatus.CREATED).body(roleMapper.toResponse(savedRole));
    }

    @Operation(summary = "Rolle aktualisieren", description = "Aktualisiert Name und Beschreibung einer vorhandenen Rolle.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Rolle erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Rolle nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanRoleUpdate
    public ResponseEntity<RoleResponse> updateRole(
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody Role updatedRole) {
        Optional<Role> existing = roleService.getRoleById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Role role = existing.get();
        role.setName(updatedRole.getName());
        role.setDescription(updatedRole.getDescription());
        Role saved = roleService.updateRole(role);
        return ResponseEntity.ok(roleMapper.toResponse(saved));
    }

    @Operation(summary = "Rolle löschen", description = "Löscht eine Rolle anhand ihrer ID.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Rolle erfolgreich gelöscht"),
        @ApiResponse(responseCode = "404", description = "Rolle nicht gefunden")
    })
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanRoleDelete
    public ResponseEntity<Void> deleteRole(
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long id) {
        Optional<Role> existing = roleService.getRoleById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        roleService.deleteRole(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- PERMISSION ASSIGNMENT ----------------

    @Operation(
        summary = "Berechtigung zu Rolle hinzufügen",
        description = "Weist einer Rolle eine Berechtigung zu. Alle Benutzer mit dieser Rolle erhalten die Berechtigung sofort (Session-Refresh)."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Berechtigung erfolgreich hinzugefügt"),
        @ApiResponse(responseCode = "404", description = "Rolle oder Berechtigung nicht gefunden")
    })
    @PostMapping("/{roleId}/permissions/{permissionId}")
    @AuthorityDefinitions.CanRoleAssignPermission
    public ResponseEntity<Void> addPermissionToRole(
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long roleId,
            @Parameter(description = "Berechtigungs-ID", required = true) @PathVariable Long permissionId) {
        rolePermissionService.addPermissionToRole(roleId, permissionId);
        return ResponseEntity.ok().build();
    }

    @Operation(
        summary = "Berechtigung von Rolle entfernen",
        description = "Entzieht einer Rolle eine Berechtigung. Alle Benutzer mit dieser Rolle verlieren die Berechtigung sofort (Session-Refresh)."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Berechtigung erfolgreich entfernt"),
        @ApiResponse(responseCode = "404", description = "Rolle oder Berechtigung nicht gefunden")
    })
    @DeleteMapping("/{roleId}/permissions/{permissionId}")
    @AuthorityDefinitions.CanRoleAssignPermission
    public ResponseEntity<Void> removePermissionFromRole(
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long roleId,
            @Parameter(description = "Berechtigungs-ID", required = true) @PathVariable Long permissionId) {
        rolePermissionService.removePermissionFromRole(roleId, permissionId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Berechtigungen einer Rolle abrufen", description = "Gibt alle Berechtigungen zurück, die einer bestimmten Rolle zugewiesen sind.")
    @ApiResponse(responseCode = "200", description = "Berechtigungen erfolgreich abgerufen")
    @GetMapping("/{roleId}/permissions")
    @AuthorityDefinitions.CanPermissionRead
    public ResponseEntity<Set<RolePermissionService.PermissionDTO>> getPermissionsByRole(
            @Parameter(description = "Rollen-ID", required = true) @PathVariable Long roleId) {
        return ResponseEntity.ok(rolePermissionService.getPermissionsByRoleId(roleId));
    }
}
