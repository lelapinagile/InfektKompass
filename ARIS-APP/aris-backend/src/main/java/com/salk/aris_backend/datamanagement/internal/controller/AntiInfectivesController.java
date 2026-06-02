package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.AntiInfectiveFullCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.AntiInfectivesPageRequest;
import com.salk.aris_backend.datamanagement.api.response.AntiInfectiveResponse;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import com.salk.aris_backend.datamanagement.internal.service.AntiInfectiveService;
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
@RequestMapping("/api/anti_infectives")
@Tag(name = "Antiinfektiva", description = "Verwaltung von Antiinfektiva (Antibiotika, Antimykotika etc.) inkl. vollständiger Hierarchiedaten")
public class AntiInfectivesController {

    private final AntiInfectiveService service;

    public AntiInfectivesController(AntiInfectiveService service) {
        this.service = service;
    }

    @Operation(summary = "Antiinfektivum erstellen", description = "Legt ein neues Antiinfektivum an.")
    @ApiResponse(responseCode = "201", description = "Antiinfektivum erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanAntiInfectivesCreate
    public ResponseEntity<AntiInfectiveResponse> create(@Valid @RequestBody AntiInfective antiInfective) {
        return ResponseEntity.status(201).body(service.create(antiInfective));
    }

    @Operation(summary = "Antiinfektivum mit vollständigen Daten erstellen", description = "Legt ein neues Antiinfektivum inklusive Dosierungen, Routen und weiterer Verknüpfungen in einem einzigen Request an.")
    @ApiResponse(responseCode = "201", description = "Antiinfektivum vollständig erstellt")
    @PostMapping("/full")
    @AuthorityDefinitions.CanAntiInfectivesCreate
    public ResponseEntity<AntiInfectiveResponse> createFull(@Valid @RequestBody AntiInfectiveFullCreateRequest request) {
        return ResponseEntity.status(201).body(service.createFull(request));
    }

    @Operation(summary = "Alle Antiinfektiva abrufen", description = "Gibt eine Liste aller vorhandenen Antiinfektiva zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanAntiInfectivesRead
    public ResponseEntity<List<AntiInfectiveResponse>> getAll() {
        return ResponseEntity.ok(service.getAllAntiInfectives());
    }

    @Operation(summary = "Antiinfektivum nach ID abrufen", description = "Gibt ein einzelnes Antiinfektivum anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Antiinfektivum gefunden"),
        @ApiResponse(responseCode = "404", description = "Antiinfektivum nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanAntiInfectivesRead
    public ResponseEntity<AntiInfectiveResponse> getById(
            @Parameter(description = "Antiinfektivum-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @Operation(summary = "Antiinfektivum aktualisieren", description = "Aktualisiert die Basisdaten eines vorhandenen Antiinfektivums.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Antiinfektivum erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Antiinfektivum nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanAntiInfectivesUpdate
    public ResponseEntity<AntiInfectiveResponse> update(
            @Parameter(description = "Antiinfektivum-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody AntiInfective updated) {
        return ResponseEntity.ok(service.updateAntiInfectives(id, updated));
    }

    @Operation(summary = "Antiinfektivum vollständig aktualisieren", description = "Aktualisiert ein Antiinfektivum inklusive aller verknüpften Daten (Dosierungen, Routen etc.).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Antiinfektivum vollständig aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Antiinfektivum nicht gefunden")
    })
    @PutMapping("/{id}/full")
    @AuthorityDefinitions.CanAntiInfectivesUpdate
    public ResponseEntity<AntiInfectiveResponse> updateFull(
            @Parameter(description = "Antiinfektivum-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody AntiInfectiveFullCreateRequest request) {
        return ResponseEntity.ok(service.updateFull(id, request));
    }

    @Operation(summary = "Antiinfektivum löschen", description = "Löscht ein Antiinfektivum anhand seiner ID.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Antiinfektivum erfolgreich gelöscht"),
        @ApiResponse(responseCode = "404", description = "Antiinfektivum nicht gefunden")
    })
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanAntiInfectivesDelete
    public ResponseEntity<Void> delete(
            @Parameter(description = "Antiinfektivum-ID", required = true) @PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Antiinfektiva suchen (paginiert)", description = "Durchsucht Antiinfektiva nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<AntiInfectiveResponse>> getPagedList(@Valid @RequestBody AntiInfectivesPageRequest request) {
        return ResponseEntity.ok(service.getPagedList(request));
    }

    @Operation(summary = "Antiinfektiva suchen (paginiert, mit Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanAntiInfectivesRead
    public ResponseEntity<PagedResponse<AntiInfectiveResponse>> getPage(@Valid @RequestBody AntiInfectivesPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(service.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Antiinfektiva-Suche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@Valid @RequestBody AntiInfectivesPageRequest request) {
        int count = service.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
