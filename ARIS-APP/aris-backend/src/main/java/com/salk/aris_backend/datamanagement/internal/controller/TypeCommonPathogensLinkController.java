package com.salk.aris_backend.datamanagement.internal.controller;

import com.salk.aris_backend.datamanagement.internal.entity.TypeCommonPathogenLink;
import com.salk.aris_backend.datamanagement.internal.service.TypeCommonPathogensLinkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/type_common_pathogens")
@Tag(name = "Typ-Erreger-Verknüpfungen", description = "Verwaltung der Verknüpfungen zwischen Infektionstypen und häufigen Erregern")
public class TypeCommonPathogensLinkController {

    private final TypeCommonPathogensLinkService service;

    public TypeCommonPathogensLinkController(TypeCommonPathogensLinkService service) {
        this.service = service;
    }

    @Operation(summary = "Alle Verknüpfungen abrufen", description = "Gibt eine Liste aller Typ-Erreger-Verknüpfungen zurück.")
    @ApiResponse(responseCode = "200", description = "Liste erfolgreich abgerufen")
    @GetMapping
    public ResponseEntity<List<TypeCommonPathogenLink>> getAll() {
        return ResponseEntity.ok(service.getAllLinks());
    }

    @Operation(summary = "Verknüpfung nach ID abrufen", description = "Gibt eine einzelne Typ-Erreger-Verknüpfung anhand ihrer ID zurück.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Verknüpfung gefunden"),
        @ApiResponse(responseCode = "404", description = "Verknüpfung nicht gefunden")
    })
    @GetMapping("/{id}")
    public ResponseEntity<TypeCommonPathogenLink> getById(
            @Parameter(description = "Verknüpfungs-ID", required = true) @PathVariable Long id) {
        return ResponseEntity.ok(service.getLinkById(id));
    }

    @Operation(summary = "Verknüpfung erstellen", description = "Verknüpft einen Infektionstyp mit einem häufigen Erreger.")
    @ApiResponse(responseCode = "201", description = "Verknüpfung erfolgreich erstellt")
    @PostMapping
    public ResponseEntity<TypeCommonPathogenLink> createLink(@RequestBody LinkRequestDto request) {
        // Creates the link between a Type and a CommonPathogen
        return ResponseEntity.status(201)
                .body(service.link(request.typeId(), request.pathogenId()));
    }

    @Operation(summary = "Verknüpfung löschen", description = "Löscht eine Typ-Erreger-Verknüpfung anhand ihrer ID.")
    @ApiResponse(responseCode = "204", description = "Verknüpfung erfolgreich gelöscht")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLink(
            @Parameter(description = "Verknüpfungs-ID", required = true) @PathVariable Long id) {
        service.deleteLinkById(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * DTO for creating a new relationship via JSON body.
     */
    public record LinkRequestDto(Long typeId, Long pathogenId) {}
}
