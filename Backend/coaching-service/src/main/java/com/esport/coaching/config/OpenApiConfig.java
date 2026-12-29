package com.esport.coaching.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    // ⬇️ NOUVEAU : adresse de la Gateway (modifiable par variable d'environnement GATEWAY_URL)
    @Value("${GATEWAY_URL:http://localhost:8090}")
    private String gatewayUrl;

    @Bean
    public OpenAPI coachingOpenApi() {
        return new OpenAPI()
                // Titre et description affichés en haut de la page Swagger
                .info(new Info()
                        .title("Coaching Service API")
                        .version("1.0")
                        .description("Offres de coaching, créneaux, réservations (PENDING → CONFIRMED → COMPLETED). "
                                + "Tous les appels passent par l'API Gateway : cliquez sur « Authorize » et collez un jeton Keycloak."))
                // ⬇️ NOUVEAU : "Try it out" appelle la GATEWAY, pas le service en direct
                .servers(List.of(new Server().url(gatewayUrl).description("API Gateway")))
                // Ajoute le bouton "Authorize" pour coller un token JWT
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }

    /**
     * ⬇️ NOUVEAU : ajoute automatiquement les réponses d'erreur (format Problem Details, RFC 9457)
     * à chaque endpoint, et retire le cadenas des GET publics (offres, coachs).
     */
    @Bean
    public OpenApiCustomizer errorResponsesCustomizer() {
        return openApi -> {
            // Schéma commun des erreurs (ce que renvoie notre GlobalExceptionHandler)
            openApi.getComponents().addSchemas("ProblemDetail", new ObjectSchema()
                    .addProperty("type", new StringSchema().example("about:blank"))
                    .addProperty("title", new StringSchema().example("Conflict"))
                    .addProperty("status", new IntegerSchema().example(409))
                    .addProperty("detail", new StringSchema().example("Ce créneau est déjà réservé"))
                    .addProperty("instance", new StringSchema().example("/api/coaching/bookings")));

            if (openApi.getPaths() == null) return;

            openApi.getPaths().forEach((url, pathItem) ->
                    pathItem.readOperationsMap().forEach((method, op) -> {
                        ApiResponses r = op.getResponses();
                        boolean write = method != PathItem.HttpMethod.GET && method != PathItem.HttpMethod.DELETE;
                        boolean publicGet = method == PathItem.HttpMethod.GET
                                && (url.startsWith("/api/coaching/offers") || url.startsWith("/api/coaching/coaches"));

                        if (publicGet) {
                            op.setSecurity(List.of());   // pas de cadenas : accessible sans jeton
                        } else {
                            add(r, "401", "Non authentifié : jeton absent, expiré ou invalide");
                            add(r, "403", "Accès refusé : rôle insuffisant ou ressource d'un autre utilisateur");
                        }
                        if (write)
                            add(r, "400", "Données invalides (validation)");
                        if (url.contains("{"))
                            add(r, "404", "Ressource introuvable");
                        if (write)
                            add(r, "409", "Règle métier non respectée (ex : créneau déjà réservé, solde insuffisant)");
                        if (url.startsWith("/api/coaching/bookings") && method == PathItem.HttpMethod.POST)
                            add(r, "503", "Service dépendant indisponible (wallet, Stripe...)");
                    }));
        };
    }

    // Ajoute une réponse d'erreur si elle n'existe pas déjà
    private static void add(ApiResponses responses, String code, String description) {
        if (responses.containsKey(code)) return;
        responses.addApiResponse(code, new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/problem+json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail")))));
    }
}