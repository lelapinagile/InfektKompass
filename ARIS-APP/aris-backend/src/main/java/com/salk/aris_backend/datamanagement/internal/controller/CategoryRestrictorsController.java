package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.CategoryRestrictorCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.CategoryRestrictorsPageRequest;
import com.salk.aris_backend.datamanagement.api.response.CategoryRestrictorResponse;
import com.salk.aris_backend.datamanagement.internal.service.CategoryRestrictorService;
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
@RequestMapping("/api/categoryrestrictors")
@Tag(name = "Kategorie-Restriktoren", description = "Verwaltung von Kategorie-Restriktoren, die die Anwendbarkeit von Behandlungen einschränken (z. B. Schwangerschaft, Nierenfunktion)")
public class CategoryRestrictorsController {

    private final CategoryRestrictorService service;

    public CategoryRestrictorsController(CategoryRestrictorService service) {
        this.service = service;
    }

    @Operation(summary = "Kategorie-Restriktor erstellen", description = "Legt einen neuen Kategorie-Restriktor an.")
    @ApiResponse(responseCode = "200", description = "Restriktor erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanCategoryRestrictorCreate
    public ResponseEntity<CategoryRestrictorResponse> create(@Valid @RequestBody CategoryRestrictorCreateRequest request) {
        return ResponseEntity.ok(service.create(request));
    }

    @Operation(summary = "Kategorie-Restriktor aktualisieren", description = "Aktualisiert einen vorhandenen Kategorie-Restriktor.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Restriktor erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Restriktor nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanCategoryRestrictorUpdate
    public ResponseEntity<CategoryRestrictorResponse> update(
            @Parameter(description = "Restriktor-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody CategoryRestrictorCreateRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @Operation(summary = "Kategorie-Restriktor löschen", description = "Löscht einen Kategorie-Restriktor anhand seiner ID.")
    @ApiResponse(responseCode = "204", description = "Restriktor erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanCategoryRestrictorDelete
    public ResponseEntity<Void> delete(
            @Parameter(description = "Restriktor-ID", required = true) @PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Kategorie-Restriktor nach ID abrufen", description = "Gibt einen einzelnen Kategorie-Restriktor anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Restriktor gefunden"),
        @ApiResponse(responseCode = "404", description = "Restriktor nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanCategoryRestrictorRead
    public ResponseEntity<CategoryRestrictorResponse> getById(
            @Parameter(description = "Restriktor-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @Operation(summary = "Alle Kategorie-Restriktoren abrufen", description = "Gibt eine Liste aller vorhandenen Kategorie-Restriktoren zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanCategoryRestrictorRead
    public ResponseEntity<List<CategoryRestrictorResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @Operation(summary = "Kategorie-Restriktoren suchen (paginiert)", description = "Durchsucht Kategorie-Restriktoren nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<CategoryRestrictorResponse>> getPagedList(@RequestBody CategoryRestrictorsPageRequest request) {
        return ResponseEntity.ok(service.getPagedList(request));
    }

    @Operation(summary = "Kategorie-Restriktoren suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanCategoryRestrictorRead
    public ResponseEntity<PagedResponse<CategoryRestrictorResponse>> getPage(@RequestBody CategoryRestrictorsPageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(service.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Restriktor-Suche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody CategoryRestrictorsPageRequest request) {
        int count = service.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
