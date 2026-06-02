package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.CommonPathogenCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.CommonPathogensPageRequest;
import com.salk.aris_backend.datamanagement.api.response.CommonPathogenResponse;
import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import com.salk.aris_backend.datamanagement.internal.service.CommonPathogenService;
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
@RequestMapping("/api/common_pathogens")
@Tag(name = "Häufige Erreger", description = "Verwaltung häufiger Krankheitserreger (Common Pathogens), die Infektionstypen zugeordnet werden")
public class CommonPathogensController {

    private final CommonPathogenService service;

    public CommonPathogensController(CommonPathogenService service) {
        this.service = service;
    }

    @Operation(summary = "Erreger erstellen", description = "Legt einen neuen häufigen Erreger an.")
    @ApiResponse(responseCode = "200", description = "Erreger erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanCommonPathogensCreate
    public ResponseEntity<CommonPathogenResponse> create(@Valid @RequestBody CommonPathogenCreateRequest request) {
        return ResponseEntity.ok(service.create(request));
    }

    @Operation(summary = "Erreger aktualisieren", description = "Aktualisiert einen vorhandenen Erreger.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Erreger erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Erreger nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanCommonPathogensUpdate
    public ResponseEntity<CommonPathogenResponse> update(
            @Parameter(description = "Erreger-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody CommonPathogen cp) {
        return ResponseEntity.ok(service.update(id, cp));
    }

    @Operation(summary = "Erreger löschen", description = "Löscht einen Erreger anhand seiner ID.")
    @ApiResponse(responseCode = "204", description = "Erreger erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanCommonPathogensDelete
    public ResponseEntity<Void> delete(
            @Parameter(description = "Erreger-ID", required = true) @PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Erreger nach ID abrufen", description = "Gibt einen einzelnen Erreger anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Erreger gefunden"),
        @ApiResponse(responseCode = "404", description = "Erreger nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanCommonPathogensRead
    public ResponseEntity<CommonPathogenResponse> getById(
            @Parameter(description = "Erreger-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @Operation(summary = "Alle Erreger abrufen", description = "Gibt eine Liste aller vorhandenen Erreger zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanCommonPathogensRead
    public ResponseEntity<List<CommonPathogenResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @Operation(summary = "Erreger suchen (paginiert)", description = "Durchsucht Erreger nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<CommonPathogenResponse>> getPagedList(@Valid @RequestBody CommonPathogensPageRequest request) {
        return ResponseEntity.ok(service.getPagedList(request));
    }

    @Operation(summary = "Erreger suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<CommonPathogenResponse>> getPage(@Valid @RequestBody CommonPathogensPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(service.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Erregersuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@Valid @RequestBody CommonPathogensPageRequest request) {
        int count = service.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
