package com.esport.rating_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** API de bout en bout (H2) : lecture publique, écriture réservée à l'administrateur, erreurs Problem Details. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(RatingApiTest.Tokens.class)
class RatingApiTest {

    /** Le jeton de test est simplement le nom du rôle : la vraie signature est vérifiée par Keycloak en production. */
    @TestConfiguration
    static class Tokens {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token).header("alg", "none").subject("u-1")
                    .claim("realm_access", Map.of("roles", List.of(token))).build();
        }
    }

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> call(String method, String path, String body, String role) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (role != null) request.header("Authorization", "Bearer " + role);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void onlyAnAdministratorCanCreateCorrectAndDeleteARating() throws Exception {
        String player = "/api/ratings/players/crud-1?gameId=90";
        String rating = "{\"playerId\":\"crud-1\",\"playerName\":\"Amine\",\"gameId\":90,\"elo\":1200}";

        assertEquals(401, call("POST", "/api/ratings", rating, null).statusCode());
        assertEquals(403, call("POST", "/api/ratings", rating, "PLAYER").statusCode());
        assertEquals(201, call("POST", "/api/ratings", rating, "ADMIN").statusCode());
        assertEquals(409, call("POST", "/api/ratings", rating, "ADMIN").statusCode());                       // déjà classé

        assertTrue(call("GET", player, null, null).body().contains("\"elo\":1200"));                          // visiteur
        assertEquals(400, call("PUT", player, "{\"elo\":99999}", "ADMIN").statusCode());
        assertTrue(call("PUT", player, "{\"elo\":1100}", "ADMIN").body().contains("\"elo\":1100"));

        assertEquals(403, call("DELETE", player, null, "ORGANIZER").statusCode());
        assertEquals(204, call("DELETE", player, null, "ADMIN").statusCode());
        assertEquals(404, call("DELETE", player, null, "ADMIN").statusCode());
    }

    @Test
    void errorsUseProblemDetails() throws Exception {
        var r = call("GET", "/api/ratings/players/nobody?gameId=1", null, null);
        assertEquals(404, r.statusCode());
        assertEquals("application/problem+json", r.headers().firstValue("Content-Type").orElse(""));
        for (String field : new String[]{"\"title\":\"Not Found\"", "\"status\":404", "\"detail\":", "\"instance\":", "\"message\":"}) {
            assertTrue(r.body().contains(field), r.body());
        }
    }

    @Test
    void openApiIsPublicAndDescribesBearerSecurity() throws Exception {
        var r = call("GET", "/v3/api-docs", null, null);
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"bearerFormat\":\"JWT\"") && r.body().contains("/api/ratings/players/{playerId}"), r.body());
    }
}
