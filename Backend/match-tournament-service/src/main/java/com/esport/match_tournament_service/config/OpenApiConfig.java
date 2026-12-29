package com.esport.match_tournament_service.config;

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

/** Documentation OpenAPI, lue à travers la gateway : http://localhost:8090/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearer";
    /** Lectures ouvertes aux visiteurs : pas de cadenas dans Swagger. */
    private static final List<String> PUBLIC_GET = List.of("/api/tournaments", "/api/matches", "/api/stats", "/api/players", "/api/games", "/api/articles");

    @Bean
    OpenAPI openApi(@Value("${GATEWAY_URL:http://localhost:8090}") String gatewayUrl) {
        return new OpenAPI()
                .info(new Info().title("Match & Tournament Service API").version("2.0").description("Jeux, tournois, inscriptions, arbres, matchs, profils et notifications. Tous les appels passent par la gateway."))
                .servers(List.of(new Server().url(gatewayUrl).description("API Gateway")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                        .description("Jeton d'accès Keycloak (realm esport)")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** Ajoute à chaque opération ses codes d'erreur, au format Problem Details (RFC 9457). */
    @Bean
    OpenApiCustomizer errorResponses() {
        return api -> {
            api.getComponents().addSchemas("ProblemDetail", new ObjectSchema()
                    .addProperty("type", new StringSchema().example("about:blank"))
                    .addProperty("title", new StringSchema().example("Not Found"))
                    .addProperty("status", new IntegerSchema().example(404))
                    .addProperty("detail", new StringSchema().example("Ressource introuvable"))
                    .addProperty("instance", new StringSchema()));
            if (api.getPaths() == null) return;
            api.getPaths().forEach((url, path) -> path.readOperationsMap().forEach((method, op) -> {
                ApiResponses r = op.getResponses();
                r.remove("500");
                if (method == PathItem.HttpMethod.GET && PUBLIC_GET.stream().anyMatch(url::startsWith)) {
                    op.setSecurity(List.of());
                } else {
                    add(r, "401", "Jeton absent, expiré ou invalide");
                    add(r, "403", "Rôle insuffisant ou ressource d'un autre utilisateur");
                }
                if (method != PathItem.HttpMethod.GET) {
                    add(r, "400", "Données invalides");
                    add(r, "409", "Règle métier non respectée");
                }
                if (url.contains("{")) add(r, "404", "Ressource introuvable");
                add(r, "503", "Service momentanément indisponible");
            }));
        };
    }

    private static void add(ApiResponses responses, String code, String description) {
        ApiResponse known = responses.get(code);
        Content problem = new Content().addMediaType("application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail")));
        responses.addApiResponse(code, new ApiResponse()
                .description(known == null || known.getDescription() == null ? description : known.getDescription()).content(problem));
    }
}
