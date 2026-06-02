package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.datamanagement.api.request.EventTypePageRequest;
import com.salk.aris_backend.datamanagement.api.response.EventTypeResponse;
import com.salk.aris_backend.datamanagement.internal.service.EventTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/event_types")
@Tag(name = "Ereignistypen", description = "Lesezugriff auf Ereignistypen (Event Types), die im Audit-Trail verwendet werden")
public class EventTypeController {

    private final EventTypeService eventTypeService;

    public EventTypeController(EventTypeService eventTypeService) {
        this.eventTypeService = eventTypeService;
    }

    @Operation(summary = "Ereignistyp nach ID abrufen", description = "Gibt einen einzelnen Ereignistyp anhand seiner ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ereignistyp gefunden"),
        @ApiResponse(responseCode = "404", description = "Ereignistyp nicht gefunden")
    })
    @GetMapping("/{id}")
    @AuthorityDefinitions.CanEventTypeRead
    public ResponseEntity<EventTypeResponse> getById(
            @Parameter(description = "Ereignistyp-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(eventTypeService.getById(id));
    }

    @Operation(summary = "Alle Ereignistypen abrufen", description = "Gibt eine Liste aller vorhandenen Ereignistypen zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    @AuthorityDefinitions.CanEventTypeRead
    public ResponseEntity<List<EventTypeResponse>> getAll() {
        return ResponseEntity.ok(eventTypeService.getAll());
    }

    @Operation(summary = "Ereignistypen suchen (paginiert)", description = "Durchsucht Ereignistypen nach Filterkriterien mit Paginierung.")
    @ApiResponse(responseCode = "200", description = "Suchergebnis erfolgreich zurückgegeben")
    @PostMapping("/search")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<List<EventTypeResponse>> getPagedList(@RequestBody EventTypePageRequest request) {
        return ResponseEntity.ok(eventTypeService.getPagedList(request));
    }

    @Operation(summary = "Ereignistypen suchen (mit Pagination-Metadaten)", description = "Wie /search, liefert aber zusätzlich Pagination-Metadaten im Response-Wrapper.")
    @ApiResponse(responseCode = "200", description = "Seite erfolgreich abgerufen")
    @PostMapping("/search/page")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<PagedResponse<EventTypeResponse>> getPage(@RequestBody EventTypePageRequest request) {
        return ResponseEntity.ok(new PagedResponse<>(eventTypeService.getPage(request)));
    }

    @Operation(summary = "Seitenanzahl für Ereignistypen-Suche", description = "Gibt die Gesamtanzahl der Seiten für die aktuelle Suchanfrage zurück.")
    @ApiResponse(responseCode = "200", description = "Seitenanzahl erfolgreich berechnet")
    @PostMapping("/pageCount")
    @AuthorityDefinitions.CanUseInternalApi
    public ResponseEntity<Map<String, Integer>> getPageCount(@RequestBody EventTypePageRequest request) {
        int count = eventTypeService.getPageCount(request);
        return ResponseEntity.ok(Map.of("pageCount", count));
    }
}
