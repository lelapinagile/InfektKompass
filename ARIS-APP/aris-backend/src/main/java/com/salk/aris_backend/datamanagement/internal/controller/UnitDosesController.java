package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.UnitDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.UnitDosesPageRequest;
import com.salk.aris_backend.datamanagement.api.response.UnitDoseResponse;
import com.salk.aris_backend.datamanagement.internal.service.UnitDoseService;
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
@RequestMapping("/api/unit_doses")
@Tag(name = "Einheitsdosen", description = "Verwaltung von Einheitsdosen (Unit Doses) für Antiinfektiva")
public class UnitDosesController {

    private final UnitDoseService service;

    public UnitDosesController(UnitDoseService service) {
        this.service = service;
    }

    @Operation(summary = "Einheitsdosis erstellen", description = "Legt eine neue Einheitsdosis an.")
    @ApiResponse(responseCode = "201", description = "Einheitsdosis erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanUnitDosesCreate
    public ResponseEntity<UnitDoseResponse> create(@Valid @RequestBody UnitDoseCreateRequest request) {
        return ResponseEntity.status(201).body(service.create(request));
    }

    @Operation(summary = "Einheitsdosen suchen (paginiert)", description = "Durchsucht Einheitsdosen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<UnitDoseResponse>> getPagedList(@RequestBody UnitDosesPageRequest request) {
        return ResponseEntity.ok(service.getPagedList(request));
    }

    @Operation(summary = "Einheitsdosen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<UnitDoseResponse>> getPage(@RequestBody UnitDosesPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(service.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Einheitsdosen-Suche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody UnitDosesPageRequest request) {
        int count = service.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }

    @Operation(summary = "Einheitsdosis nach ID abrufen", description = "Gibt eine einzelne Einheitsdosis anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Einheitsdosis gefunden"),
        @ApiResponse(responseCode = "404", description = "Einheitsdosis nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanUnitDosesRead
    public ResponseEntity<UnitDoseResponse> getById(
            @Parameter(description = "Einheitsdosis-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @Operation(summary = "Einheitsdosis aktualisieren", description = "Aktualisiert eine vorhandene Einheitsdosis.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Einheitsdosis erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Einheitsdosis nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanUnitDosesUpdate
    public ResponseEntity<UnitDoseResponse> update(
            @Parameter(description = "Einheitsdosis-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody UnitDoseCreateRequest updated) {
        return ResponseEntity.ok(service.update(id, updated));
    }

    @Operation(summary = "Einheitsdosis löschen", description = "Löscht eine Einheitsdosis anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Einheitsdosis erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanUnitDosesDelete
    public ResponseEntity<Void> delete(
            @Parameter(description = "Einheitsdosis-ID", required = true) @PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
