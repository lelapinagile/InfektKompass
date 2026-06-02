package com.salk.aris_backend.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI arisOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ARIS Backend API")
                        .description("REST API für das ARIS (Antibiotic Resistance Information System) Backend. " +
                                "Stellt Endpunkte für Benutzerverwaltung, Datenverwaltung, Audit-Trail, " +
                                "Authentifizierung und Report-Generierung bereit.")
                        .version("0.0.1-SNAPSHOT"))
                .servers(List.of(
                        new Server().url("/").description("Aktueller Server")
                ))
                .addSecurityItem(new SecurityRequirement().addList("cookieAuth"))
                .components(new Components()
                        .addSecuritySchemes("cookieAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)
                                        .name("ID")
                                        .description("Session-Cookie nach erfolgreichem Login via /api/auth/login")));
    }
}

