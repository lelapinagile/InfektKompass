package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDoseRouteLink;
import com.salk.aris_backend.datamanagement.internal.service.UnitDoseRouteLinkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/unit_dose_routes")
@Tag(name = "Einheitsdosis-Routen-Verknüpfungen", description = "Verwaltung der Verknüpfungen zwischen Einheitsdosen und Applikationsrouten")
public class UnitDoseRouteLinkController {

    private final UnitDoseRouteLinkService service;

    public UnitDoseRouteLinkController(UnitDoseRouteLinkService service) {
        this.service = service;
    }

    @Operation(summary = "Alle Verknüpfungen abrufen", description = "Gibt eine Liste aller Einheitsdosis-Routen-Verknüpfungen zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    public ResponseEntity<List<UnitDoseRouteLink>> getAll() {
        return ResponseEntity.ok(service.getAllLinks());
    }

    @Operation(summary = "Verknüpfung nach ID abrufen", description = "Gibt eine einzelne Verknüpfung anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Verknüpfung gefunden"),
        @ApiResponse(responseCode = "404", description = "Verknüpfung nicht gefunden")
    })
    @GetMapping("/{id}")
    public ResponseEntity<UnitDoseRouteLink> getById(
            @Parameter(description = "Verknüpfungs-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(service.getLinkById(id));
    }

    @Operation(summary = "Verknüpfung erstellen", description = "Verknüpft eine Einheitsdosis mit einer Applikationsroute.")
    @ApiResponse(responseCode = "201", description = "Verknüpfung erfolgreich erstellt")
    @PostMapping
    public ResponseEntity<UnitDoseRouteLink> createLink(@RequestBody LinkRequestDto request) {
        return ResponseEntity.status(201)
                .body(service.createLink(request.unitDoseId(), request.routeId()));
    }

    @Operation(summary = "Verknüpfung nach ID löschen", description = "Löscht eine Einheitsdosis-Routen-Verknüpfung anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Verknüpfung erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLink(
            @Parameter(description = "Verknüpfungs-ID", required = true) @PathVariable Long id) {
        service.deleteLinkById(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Verknüpfung nach Paar löschen", description = "Löscht die Verknüpfung zwischen einer bestimmten Einheitsdosis und Applikationsroute anhand ihrer jeweiligen IDs.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Verknüpfung erfolgreich gelöscht"),
        @ApiResponse(responseCode = "404", description = "Verknüpfung nicht gefunden")
    })
    @DeleteMapping("/by-pair")
    public ResponseEntity<Void> deleteByPair(
            @Parameter(description = "Einheitsdosis-ID", required = true) @RequestParam Long unitDoseId,
            @Parameter(description = "Routen-ID", required = true) @RequestParam Long routeId) {
        service.deleteLinkByPair(unitDoseId, routeId);
        return ResponseEntity.noContent().build();
    }

    public record LinkRequestDto(Long unitDoseId, Long routeId) {}
}
