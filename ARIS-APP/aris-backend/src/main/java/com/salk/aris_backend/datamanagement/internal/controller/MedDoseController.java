package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.MedDoseCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.MedDosePageRequest;
import com.salk.aris_backend.datamanagement.api.response.MedDoseResponse;
import com.salk.aris_backend.datamanagement.internal.service.MedDoseService;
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
@RequestMapping("/api/med_doses")
@Tag(name = "Medikamentendosen", description = "Verwaltung von medizinischen Dosierungsangaben (Med Doses) für Behandlungen")
public class MedDoseController {

    private final MedDoseService medDoseService;

    public MedDoseController(MedDoseService medDoseService) {
        this.medDoseService = medDoseService;
    }

    @Operation(summary = "Medikamentendosis erstellen", description = "Legt eine neue Dosierungsangabe an.")
    @ApiResponse(responseCode = "201", description = "Dosierungsangabe erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanMedDoseCreate
    public ResponseEntity<MedDoseResponse> create(@Valid @RequestBody MedDoseCreateRequest request) {
        return ResponseEntity.status(201).body(medDoseService.createFromDTO(request));
    }

    @Operation(summary = "Medikamentendosis aktualisieren", description = "Aktualisiert eine vorhandene Dosierungsangabe.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Dosierungsangabe erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Dosierungsangabe nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanMedDoseUpdate
    public ResponseEntity<MedDoseResponse> update(
            @Parameter(description = "Dosierungs-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody MedDoseCreateRequest request) {
        return ResponseEntity.ok(medDoseService.update(id, request));
    }

    @Operation(summary = "Medikamentendosen suchen (paginiert)", description = "Durchsucht Dosierungsangaben nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<MedDoseResponse>> getPagedList(@RequestBody MedDosePageRequest request) {
        return ResponseEntity.ok(medDoseService.getPagedList(request));
    }

    @Operation(summary = "Medikamentendosen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<MedDoseResponse>> getPage(@RequestBody MedDosePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(medDoseService.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Dosierungs-Suche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody MedDosePageRequest request) {
        int count = medDoseService.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }

    @Operation(summary = "Medikamentendosis löschen", description = "Löscht eine Dosierungsangabe anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Dosierungsangabe erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanMedDoseDelete
    public ResponseEntity<Void> delete(
            @Parameter(description = "Dosierungs-ID", required = true) @PathVariable Long id) {
        medDoseService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
