package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.TypeCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.TypePageRequest;
import com.salk.aris_backend.datamanagement.api.response.TreatmentResponse;
import com.salk.aris_backend.datamanagement.api.response.TypeResponse;
import com.salk.aris_backend.datamanagement.api.response.TypeTreeResponse;
import com.salk.aris_backend.datamanagement.internal.service.TypeService;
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
@RequestMapping("/api/types")
@Tag(name = "Typen", description = "Verwaltung von Infektionstypen (z. B. Organsystem-Kategorien) inkl. Hierarchiestruktur und Pathogen-Verknüpfungen")
public class TypeController {
    private final TypeService typeService;


    public TypeController(
            TypeService typeService) {
        this.typeService = typeService;
    }
    public record TypeSummary(Long id, String name) {}

    // ---------------- CRUD ----------------

    @Operation(summary = "Typ erstellen", description = "Legt einen neuen Infektionstyp an.")
    @ApiResponse(responseCode = "200", description = "Typ erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanTypeCreate
    public ResponseEntity<TypeResponse> createType(@Valid @RequestBody TypeCreateRequest request) {
        return ResponseEntity.ok(typeService.createFromDTO(request));
    }

    @Operation(summary = "Typ vollständig erstellen", description = "Legt einen neuen Typ inklusive Pathogen-Verknüpfungen und Behandlungen an.")
    @ApiResponse(responseCode = "201", description = "Typ vollständig erstellt")
    @PostMapping("/full")
    @AuthorityDefinitions.CanTypeCreate
    public ResponseEntity<TypeResponse> createFullType(@Valid @RequestBody TypeCreateRequest request) {
        return ResponseEntity.status(201).body(typeService.createFullType(request));
    }

    @Operation(summary = "Typ nach ID abrufen", description = "Gibt einen einzelnen Typ anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Typ gefunden"),
        @ApiResponse(responseCode = "404", description = "Typ nicht gefunden")
    })
    @GetMapping("/{typeId}")
    @AuthorityDefinitions.CanTypeRead
    public ResponseEntity<TypeResponse> getTypeById(
            @Parameter(description = "Typ-ID", required = true) @PathVariable Long typeId) {
        return ResponseEntity.ok(typeService.getTypeById(typeId));
    }

    @Operation(summary = "Typ aktualisieren", description = "Aktualisiert die Basisdaten eines vorhandenen Typs.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Typ erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Typ nicht gefunden")
    })
    @PutMapping("/{typeId}")
    @AuthorityDefinitions.CanTypeUpdate
    public ResponseEntity<TypeResponse> updateType(
            @Parameter(description = "Typ-ID", required = true) @PathVariable Long typeId,
            @Valid @RequestBody TypeCreateRequest request) {
        return ResponseEntity.ok(typeService.updateTypeFromDTO(typeId, request));
    }

    @Operation(summary = "Typ vollständig aktualisieren", description = "Aktualisiert einen Typ inklusive Pathogen-Verknüpfungen und Behandlungen.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Typ vollständig aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Typ nicht gefunden")
    })
    @PutMapping("/{typeId}/full")
    @AuthorityDefinitions.CanTypeUpdate
    public ResponseEntity<TypeResponse> updateFullType(
            @Parameter(description = "Typ-ID", required = true) @PathVariable Long typeId,
            @Valid @RequestBody TypeCreateRequest request) {
        return ResponseEntity.ok(typeService.updateFullType(typeId, request));
    }

    @Operation(summary = "Typ löschen", description = "Löscht einen Typ anhand seiner ID.")
    @ApiResponse(responseCode = "204", description = "Typ erfolgreich gelöscht")
    @DeleteMapping("/{typeId}")
    @AuthorityDefinitions.CanTypeDelete
    public ResponseEntity<Void> deleteType(
            @Parameter(description = "Typ-ID", required = true) @PathVariable Long typeId) {
        typeService.deleteType(typeId);
        return ResponseEntity.noContent().build();
    }

    // ---------------- SEARCH & PAGINATION ----------------

    @Operation(summary = "Typen suchen (paginiert)", description = "Durchsucht Typen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<TypeResponse>> getPagedList(@RequestBody TypePageRequest request) {
        return ResponseEntity.ok(typeService.getPagedList(request));
    }

    @Operation(summary = "Typen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<TypeResponse>> getPage(@RequestBody TypePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(typeService.getPage(request)));
    }

    @Operation(summary = "Typen-Seite (ID + Name)", description = "Wie /search/page, liefert aber nur ID und Name der Typen als Kurzliste mit Pagination-Metadaten.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page/names")
    @AuthorityDefinitions.CanTypeRead
    public ResponseEntity<PagedResponse<TypeSummary>> getPageNames(@RequestBody TypePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(typeService.getPage(request).map(type -> new TypeSummary(type.id(), type.name()))));
    }

    @Operation(summary = "Seitenanzahl für Typensuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody TypePageRequest request) {
        int count = typeService.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }

    @Operation(summary = "Typ-Kurzliste (ID + Name)", description = "Gibt eine Kurzliste mit ID und Name der gefundenen Typen zurück, geeignet für Dropdown-Auswahlen.")
    @ApiResponse(responseCode = "200", description = "Kurzliste erfolgreich abgerufen")
    @PostMapping("/search/names")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<TypeSummary>> getSummaryBySearch(@RequestBody TypePageRequest request) {
        List<TypeSummary> summary = typeService.getPagedList(request).stream()
                .map(type -> new TypeSummary(type.id(), type.name()))
                .toList();
        return ResponseEntity.ok(summary);
    }

    @Operation(summary = "Kindtypen als Baumstruktur", description = "Gibt alle direkten und indirekten Kindtypen eines Typs als Baumstruktur zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Baum erfolgreich abgerufen"),
        @ApiResponse(responseCode = "404", description = "Typ nicht gefunden")
    })
    @GetMapping("/{id}/children")
    @AuthorityDefinitions.CanTypeRead
    public ResponseEntity<TypeTreeResponse> getTree(
            @Parameter(description = "Typ-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(typeService.getTree(id));
    }

    @Operation(summary = "Vollständiger Baum ab Wurzel", description = "Gibt den vollständigen Baum ab dem Wurzelelement des angegebenen Typs zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Baum erfolgreich abgerufen"),
        @ApiResponse(responseCode = "404", description = "Typ nicht gefunden")
    })
    @GetMapping("/{id}/root-tree")
    @AuthorityDefinitions.CanTypeRead
    public ResponseEntity<TypeTreeResponse> getRootTree(
            @Parameter(description = "Typ-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(typeService.getRootTree(id));
    }

    @PutMapping("/{childId}/parent/{parentId}")
    @AuthorityDefinitions.CanTypeUpdate
    public ResponseEntity<TypeResponse> addTypeToParent(@PathVariable Long childId, @PathVariable Long parentId) {
        return ResponseEntity.ok(typeService.addTypeToParent(childId, parentId));
    }

//    @GetMapping("/{typeId}/siblings")
//    public ResponseEntity<List<TypeResponse>> getSiblings(@PathVariable Long typeId) {
//        return ResponseEntity.ok(typeService.getSiblings(typeId));
//    }

    @GetMapping("/{typeId}/treatments")
    @AuthorityDefinitions.CanTypeRead
    public ResponseEntity<List<TreatmentResponse>> getTreatmentsOfType(@PathVariable Long typeId) {
        TypeResponse type = typeService.getTypeById(typeId);
        return ResponseEntity.ok(type.treatments().stream().toList());
    }

}

