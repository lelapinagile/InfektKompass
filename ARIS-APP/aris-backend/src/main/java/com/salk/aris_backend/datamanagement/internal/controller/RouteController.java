package com.salk.aris_backend.datamanagement.internal.controller;

import com.fasterxml.jackson.annotation.JsonView;
import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.internal.dto.CreateRequest.RouteCreateRequest;
import com.salk.aris_backend.datamanagement.api.request.RoutePageRequest;
import com.salk.aris_backend.datamanagement.api.response.RouteResponse;
import com.salk.aris_backend.datamanagement.internal.service.RouteService;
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
@RequestMapping("/api/routes")
@Tag(name = "Applikationsrouten", description = "Verwaltung von Applikationsrouten (z. B. oral, intravenös) für Antiinfektiva-Dosierungen")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService systemService) {
        this.routeService = systemService;
    }

    @Operation(summary = "Route erstellen", description = "Legt eine neue Applikationsroute an.")
    @ApiResponse(responseCode = "201", description = "Route erfolgreich erstellt")
    @PostMapping
    @AuthorityDefinitions.CanRouteCreate
    public ResponseEntity<RouteResponse> createRoute(@Valid @RequestBody RouteCreateRequest routeCreateDTO) {
        return ResponseEntity.status(201).body(routeService.createRouteFromDTO(routeCreateDTO));
    }

    @Operation(summary = "Route aktualisieren", description = "Aktualisiert eine vorhandene Applikationsroute.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Route erfolgreich aktualisiert"),
        @ApiResponse(responseCode = "404", description = "Route nicht gefunden")
    })
    @PutMapping("/{id}")
    @AuthorityDefinitions.CanRouteUpdate
    public ResponseEntity<RouteResponse> updateRoute(
            @Parameter(description = "Routen-ID", required = true) @PathVariable Long id,
            @Valid @RequestBody RouteCreateRequest routeCreateDTO) {
        return ResponseEntity.ok(routeService.updateRoute(id, routeCreateDTO));
    }

    @Operation(summary = "Route löschen", description = "Löscht eine Applikationsroute anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Route erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanRouteDelete
    public ResponseEntity<Void> deleteRoute(
            @Parameter(description = "Routen-ID", required = true) @PathVariable Long id) {
        routeService.deleteRoute(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Route nach ID abrufen", description = "Gibt eine einzelne Applikationsroute anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Route gefunden"),
        @ApiResponse(responseCode = "404", description = "Route nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanRouteRead
    public ResponseEntity<RouteResponse> getRouteById(
            @Parameter(description = "Routen-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(routeService.getRouteById(id));
    }

    @Operation(summary = "Alle Routen abrufen", description = "Gibt eine Liste aller vorhandenen Applikationsrouten zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanRouteRead
    public ResponseEntity<List<RouteResponse>> getAllSystems() {
        return ResponseEntity.ok(routeService.getAllRoutes());
    }

    @Operation(summary = "Routen suchen (paginiert)", description = "Durchsucht Applikationsrouten nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<RouteResponse>> getPagedList(@RequestBody RoutePageRequest request) {
        return ResponseEntity.ok(routeService.getPagedList(request));
    }

    @Operation(summary = "Routen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanRouteRead
    public ResponseEntity<PagedResponse<RouteResponse>> getPage(@RequestBody RoutePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(routeService.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Routensuche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody RoutePageRequest request) {
        int count = routeService.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
