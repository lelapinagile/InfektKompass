package com.salk.aris_backend.authentication.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/test")
@Tag(name = "Test", description = "Einfache Test-Endpunkte zur Prüfung der Verbindung und Authentifizierung")
public class PingController {

    @Operation(
        summary = "Privater Ping (authentifiziert)",
        description = "Gibt 'pong' zurück. Erfordert die Berechtigung PING. Dient zur Überprüfung, ob der Benutzer korrekt authentifiziert und autorisiert ist."
    )
    @ApiResponse(responseCode = "200", description = "Verbindung erfolgreich – pong")
    @ApiResponse(responseCode = "403", description = "Zugriff verweigert – fehlende Berechtigung PING")
    @AuthorityDefinitions.CanPing
    @GetMapping("/private-ping")
    public String private_ping(){
        return "pong";
    }
}
