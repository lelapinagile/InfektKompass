package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentCreateRequest;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TreatmentFullCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.TreatmentPageRequest;
import com.salk.aris_backend.datamanagement.api.response.TreatmentResponse;
import com.salk.aris_backend.datamanagement.internal.service.TreatmentService;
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
@RequestMapping("/api/treatments")
@Tag(name = "Behandlungen", description = "Verwaltung von Behandlungsempfehlungen (Treatments) für Infektionen")
public class TreatmentController {

    private final TreatmentService treatmentService;

    public TreatmentController(TreatmentService treatmentService) {
        this.treatmentService = treatmentService;
    }

    @Operation(summary = "Behandlung erstellen", description = "Legt eine neue Behandlungsempfehlung an.")
    @ApiResponse(responseCode = "201", description = "Behandlung erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanTreatmentCreate
    public ResponseEntity<TreatmentResponse> create(@Valid @RequestBody TreatmentCreateRequest request) {
        return ResponseEntity.status(201).body(treatmentService.createFromDTO(request));
    }

    @Operation(summary = "Behandlung vollständig erstellen", description = "Legt eine neue Behandlung inklusive aller verknüpften Antiinfektiva und Dosierungen an.")
    @ApiResponse(responseCode = "201", description = "Behandlung vollständig erstellt")
    @PostMapping("/full")
    @AuthorityDefinitions.CanTreatmentCreate
    public ResponseEntity<TreatmentResponse> createFull(@Valid @RequestBody TreatmentFullCreateRequest request) {
        return ResponseEntity.status(201).body(treatmentService.createFull(request));
    }

    @Operation(summary = "Behandlung nach ID abrufen", description = "Gibt eine einzelne Behandlung anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Behandlung gefunden"),
        @ApiResponse(responseCode = "404", description = "Behandlung nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanTreatmentRead
    public ResponseEntity<TreatmentResponse> getOne(
            @Parameter(description = "Behandlungs-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(treatmentService.getTreatmentById(id));
    }

    @Operation(summary = "Behandlung aktualisieren", description = "Aktualisiert eine vorhandene Behandlungsempfehlung.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Behandlung erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Behandlung nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanTreatmentUpdate
    public ResponseEntity<TreatmentResponse> update(
            @Parameter(description = "Behandlungs-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody TreatmentCreateRequest request) {
        return ResponseEntity.ok(treatmentService.update(id, request));
    }

    @Operation(summary = "Behandlung löschen", description = "Löscht eine Behandlungsempfehlung anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Behandlung erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanTreatmentDelete
    public ResponseEntity<Void> delete(
            @Parameter(description = "Behandlungs-ID", required = true) @PathVariable Long id) {
        treatmentService.deleteTreatment(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Behandlungen suchen (paginiert)", description = "Durchsucht Behandlungen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<TreatmentResponse>> getPagedList(@RequestBody TreatmentPageRequest request) {
        return ResponseEntity.ok(treatmentService.getPagedList(request));
    }

    @Operation(summary = "Behandlungen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<TreatmentResponse>> getPage(@RequestBody TreatmentPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(treatmentService.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Behandlungssuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody TreatmentPageRequest request) {
        int count = treatmentService.createPage(request).getTotalPages();
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
