package com.esport.coaching.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI coachingOpenApi() {
        return new OpenAPI()
                // Titre et description affichés en haut de la page Swagger
                .info(new Info()
                        .title("Coaching Service API")
                        .version("1.0")
                        .description("Offres de coaching, créneaux, réservations (PENDING → CONFIRMED → COMPLETED)"))
                // Ajoute le bouton "Authorize" pour coller un token JWT
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}