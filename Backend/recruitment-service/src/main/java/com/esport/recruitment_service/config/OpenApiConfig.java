package com.esport.recruitment_service.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation OpenAPI du microservice Recruitment.
 * Accessible via la Gateway : http://localhost:8095/recruitment-service/swagger-ui/index.html
 * Le bouton "Authorize" accepte le jeton JWT Keycloak (bearer) ; les appels passent ensuite par la Gateway.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI recruitmentOpenApi() {
        return new OpenAPI()
                .addServersItem(new Server().url("/recruitment-service").description("Via la Gateway"))
                .info(new Info()
                        .title("Recruitment Service API")
                        .version("2.0")
                        .description("""
                                Offres de recrutement et candidatures de la plateforme e-sport.
                                Codes de retour : 200/201 succès, 204 suppression, 400 donnée invalide ou tournoi d'un autre jeu,
                                401 jeton absent ou invalide (Gateway), 403 rôle insuffisant (Gateway), 404 ressource inconnue,
                                409 conflit (Elo insuffisant, doublon, état incompatible), 503 microservice partenaire indisponible.
                                Rôles : RECRUITER (tout), PLAYER (lecture, postuler, retirer sa candidature).""")
                        .contact(new Contact().name("Yasmine TonNom - 5SIM1 ESPRIT")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}