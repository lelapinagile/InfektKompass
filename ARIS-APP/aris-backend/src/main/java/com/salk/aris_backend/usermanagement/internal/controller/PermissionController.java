package com.salk.aris_backend.usermanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.usermanagement.api.PermissionPageRequest;
import com.salk.aris_backend.usermanagement.internal.entity.Permission;
import com.salk.aris_backend.usermanagement.internal.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/permission")
@Tag(name = "Berechtigungen", description = "CRUD-Operationen für Berechtigungen (Permissions)")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Operation(summary = "Alle Berechtigungen abrufen", description = "Gibt eine Liste aller vorhandenen Berechtigungen zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanPermissionRead
    public ResponseEntity<List<Permission>> getAllPermissions() {
        return ResponseEntity.ok(permissionService.getAllPermissions());
    }

    @Operation(summary = "Berechtigung nach ID abrufen", description = "Gibt eine einzelne Berechtigung anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Berechtigung gefunden"),
        @ApiResponse(responseCode = "404", description = "Berechtigung nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanPermissionRead
    public ResponseEntity<Permission> getPermissionById(
            @Parameter(description = "Berechtigungs-ID", required = true) @PathVariable Long id) {
        return permissionService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Neue Berechtigung erstellen", description = "Legt eine neue Berechtigung mit Name und Beschreibung an.")
    @ApiResponse(responseCode = "200", description = "Berechtigung erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Permission> createPermission(@Valid @RequestBody Permission permission) {
        permission.setPermissionId(null);
        return ResponseEntity.ok(permissionService.save(permission));
    }

    @Operation(summary = "Berechtigung aktualisieren", description = "Aktualisiert Name und Beschreibung einer vorhandenen Berechtigung.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Berechtigung erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Berechtigung nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Permission> updatePermission(
            @Parameter(description = "Berechtigungs-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody Permission updatedPermission) {
        Optional<Permission> existing = permissionService.findById(id);
        if (existing.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Permission permission = existing.get();
        permission.setName(updatedPermission.getName());
        permission.setDescription(updatedPermission.getDescription());
        return ResponseEntity.ok(permissionService.save(permission));
    }

    @Operation(summary = "Berechtigung löschen", description = "Löscht eine Berechtigung anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Berechtigung erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Void> deletePermission(
            @Parameter(description = "Berechtigungs-ID", required = true) @PathVariable Long id) {
        permissionService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- SEARCH & PAGINATION (INTERNAL) ----------------

    @Operation(summary = "Berechtigungen suchen (paginiert)", description = "Durchsucht Berechtigungen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<Permission>> searchPermissions(@RequestBody PermissionPageRequest request) {
        return ResponseEntity.ok(permissionService.getPagedList(request));
    }

    @Operation(summary = "Berechtigungen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanPermissionRead
    public ResponseEntity<PagedResponse<Permission>> getPermissionPage(@RequestBody PermissionPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(permissionService.getPageForController(request)));
    }

    @Operation(summary = "Seitenanzahl für Berechtigungssuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Berechtigungssuche zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody PermissionPageRequest request) {
        return ResponseEntity.ok(Map.of("pageCount", permissionService.getPageCount(request)));
    }
}
