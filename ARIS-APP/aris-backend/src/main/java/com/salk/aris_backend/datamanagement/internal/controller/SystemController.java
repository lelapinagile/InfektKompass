package com.salk.aris_backend.datamanagement.internal.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.SystemCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.SystemPageRequest;
import com.salk.aris_backend.datamanagement.api.response.SystemResponse;
import com.salk.aris_backend.datamanagement.internal.service.SystemService;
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

@RestController
@RequestMapping("/api/systems")
@Tag(name = "Organsysteme", description = "Verwaltung von Organsystemen (Systems), denen Infektionstypen zugeordnet werden")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @Operation(summary = "Organsystem erstellen", description = "Legt ein neues Organsystem an.")
    @ApiResponse(responseCode = "201", description = "Organsystem erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanSystemCreate
    public ResponseEntity<SystemResponse> createSystem(@Valid @RequestBody SystemCreateRequest request) {
        return ResponseEntity.status(201).body(systemService.createSystemFromDTO(request));
    }

    @Operation(summary = "Organsystem aktualisieren", description = "Aktualisiert ein vorhandenes Organsystem.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Organsystem erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Organsystem nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanSystemUpdate
    public ResponseEntity<SystemResponse> updateSystem(
            @Parameter(description = "System-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody SystemCreateRequest system) {
        return ResponseEntity.ok(systemService.updateSystemFromDTO(id, system));
    }

    @Operation(summary = "Organsystem löschen", description = "Löscht ein Organsystem anhand seiner ID.")
    @ApiResponse(responseCode = "204", description = "Organsystem erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanSystemDelete
    public ResponseEntity<Void> deleteSystem(
            @Parameter(description = "System-ID", required = true) @PathVariable Long id) {
        systemService.deleteSystem(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Organsystem nach ID abrufen", description = "Gibt ein einzelnes Organsystem anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Organsystem gefunden"),
        @ApiResponse(responseCode = "404", description = "Organsystem nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanSystemRead
    public ResponseEntity<SystemResponse> getSystemById(
            @Parameter(description = "System-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(systemService.getSystemById(id));
    }

    @Operation(summary = "Alle Organsysteme abrufen", description = "Gibt eine Liste aller vorhandenen Organsysteme zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanSystemRead
    public ResponseEntity<List<SystemResponse>> getAllSystems() {
        return ResponseEntity.ok(systemService.getAllSystems());
    }

    @Operation(summary = "Organsysteme suchen (paginiert)", description = "Durchsucht Organsysteme nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<SystemResponse>> getPagedList(@RequestBody SystemPageRequest request) {
        return ResponseEntity.ok(systemService.getPagedList(request));
    }

    @Operation(summary = "Organsysteme suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanSystemRead
    public ResponseEntity<PagedResponse<SystemResponse>> getPage(@RequestBody SystemPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(systemService.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Organsystemsuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody SystemPageRequest request) {
        int count = systemService.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
