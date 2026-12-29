package com.esport.recruitment_service;

import com.esport.recruitment_service.client.CoachingClient;
import com.esport.recruitment_service.client.MatchTournamentClient;
import com.esport.recruitment_service.client.PlayerRatingDto;
import com.esport.recruitment_service.client.RatingClient;
import com.esport.recruitment_service.messaging.ApplicationSubmittedEvent;
import com.esport.recruitment_service.messaging.OfferAcceptedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Service dans la plateforme (esport.security.enabled=true) : identité lue dans le jeton, chacun ses offres et candidatures. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "esport.security.enabled=true", "esport.events.exchange=gaming.events",
        "spring.datasource.url=jdbc:h2:mem:recruitment-secured;MODE=MySQL;DB_CLOSE_DELAY=-1"})
class PlatformSecurityTest {

    /** Jeton de test : "sub_ROLE_ROLE". La vraie signature est vérifiée par Keycloak dans la plateforme. */
    @TestConfiguration
    static class Tokens {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                List<String> parts = List.of(token.split("_"));
                return Jwt.withTokenValue(token).header("alg", "none").subject(parts.get(0))
                        .claim("realm_access", Map.of("roles", parts.subList(1, parts.size()))).build();
            };
        }
    }

    private static final String RECRUITER = "r1_RECRUITER_PLAYER";
    private static final String OTHER_RECRUITER = "r2_RECRUITER_PLAYER";
    private static final String PLAYER = "a3f0c9d2-77aa-4c1b-9c55-0f6f6f1b2e3d_PLAYER";
    private static final String OTHER_PLAYER = "p2_PLAYER";
    private static final String ADMIN = "adm_ADMIN";
    private static final String OPENING = "{\"organizationId\":1,\"gameId\":1,\"title\":\"Mid laner\",\"minElo\":%d}";

    @MockitoBean
    private MatchTournamentClient matchClient;
    @MockitoBean
    private CoachingClient coachingClient;
    @MockitoBean
    private RatingClient ratingClient;
    @MockitoBean
    private RabbitTemplate rabbit;

    @Value("${local.server.port}")
    private int port;
    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> call(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private int status(String method, String path, String token, String body) throws Exception {
        return call(method, path, token, body).statusCode();
    }

    private long created(HttpResponse<String> response) {
        assertEquals(201, response.statusCode(), response.body());
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(response.body());
        assertTrue(m.find());
        return Long.parseLong(m.group(1));
    }

    private long opening(int minElo) throws Exception {
        return created(call("POST", "/api/openings", RECRUITER, OPENING.formatted(minElo)));
    }

    @Test
    void visitorOnlyReadsOpenings() throws Exception {
        long id = opening(0);
        assertEquals(200, status("GET", "/api/openings", null, null));
        assertEquals(200, status("GET", "/api/openings/" + id, null, null));
        assertEquals(401, status("GET", "/api/openings/" + id + "/ecosystem", null, null));
        assertEquals(401, status("POST", "/api/openings", null, OPENING.formatted(0)));
        assertEquals(401, status("GET", "/api/applications", null, null));
        assertEquals(401, status("POST", "/api/applications", null, "{\"openingId\":" + id + "}"));
        assertEquals(401, status("GET", "/api/recruitment/stats/players/p2", null, null));
        assertEquals(401, status("GET", "/api/recruitment/events", null, null));
    }

    @Test
    void onlyTheOwnerManagesAnOpening() throws Exception {
        long id = opening(0);
        assertTrue(call("GET", "/api/openings/" + id, null, null).body().contains("\"recruiterId\":\"r1\""));
        assertEquals(403, status("POST", "/api/openings", PLAYER, OPENING.formatted(0)));
        for (String token : List.of(PLAYER, OTHER_RECRUITER)) {
            assertEquals(403, status("PUT", "/api/openings/" + id, token, OPENING.formatted(10)));
            assertEquals(403, status("PUT", "/api/openings/" + id + "/close", token, null));
            assertEquals(403, status("DELETE", "/api/openings/" + id, token, null));
        }
        assertEquals(200, status("PUT", "/api/openings/" + id, RECRUITER, OPENING.formatted(10)));
        assertEquals(200, status("PUT", "/api/openings/" + id + "/close", ADMIN, null));
        assertEquals(204, status("DELETE", "/api/openings/" + id, RECRUITER, null));
    }

    @Test
    void aPlayerAppliesOnlyForThemselves() throws Exception {
        long id = opening(1000);
        String sub = PLAYER.substring(0, PLAYER.indexOf('_'));
        when(ratingClient.getPlayerRating("p2", 1L)).thenReturn(new PlayerRatingDto("p2", 1L, 900, 3, 0, 3));

        assertEquals(403, status("POST", "/api/applications", PLAYER, "{\"openingId\":" + id + ",\"playerId\":\"p2\"}"));
        assertEquals(409, status("POST", "/api/applications", OTHER_PLAYER, "{\"openingId\":" + id + "}"));   // ELO trop bas
        assertEquals(409, status("POST", "/api/applications", RECRUITER, "{\"openingId\":" + id + "}"));      // sa propre offre
        HttpResponse<String> applied = call("POST", "/api/applications", PLAYER, "{\"openingId\":" + id + "}");
        long application = created(applied);
        assertTrue(applied.body().contains(sub));
        verify(rabbit).convertAndSend(eq("gaming.events"), eq("application.submitted"),
                (Object) argThat(e -> e instanceof ApplicationSubmittedEvent a && a.playerId().equals(sub) && a.recruiterId().equals("r1")));

        // visible par le joueur, le recruteur de l'offre et l'ADMIN ; par personne d'autre
        for (String token : List.of(PLAYER, RECRUITER, ADMIN)) {
            assertEquals(200, status("GET", "/api/applications/" + application, token, null));
            assertTrue(call("GET", "/api/applications", token, null).body().contains(sub), token);
        }
        for (String token : List.of(OTHER_PLAYER, OTHER_RECRUITER)) {
            assertEquals(403, status("GET", "/api/applications/" + application, token, null));
            for (String filter : List.of("", "?openingId=" + id, "?playerId=" + sub)) {
                assertFalse(call("GET", "/api/applications" + filter, token, null).body().contains(sub), token + filter);
            }
            assertEquals(403, status("PUT", "/api/applications/" + application + "/accept", token, null));
            assertEquals(403, status("PUT", "/api/applications/" + application + "/reject", token, null));
            assertEquals(403, status("PUT", "/api/applications/" + application + "/withdraw", token, null));
            assertEquals(403, status("DELETE", "/api/applications/" + application, token, null));
        }
        assertEquals(403, status("PUT", "/api/applications/" + application + "/accept", PLAYER, null));
        assertEquals(403, status("DELETE", "/api/applications/" + application, PLAYER, null));
        assertEquals(403, status("PUT", "/api/applications/" + application + "/withdraw", RECRUITER, null));

        assertEquals(200, status("PUT", "/api/applications/" + application + "/accept", RECRUITER, null));
        verify(rabbit).convertAndSend(eq("gaming.events"), eq("offer.accepted"),
                (Object) argThat(e -> e instanceof OfferAcceptedEvent a && a.playerId().equals(sub) && a.openingTitle().equals("Mid laner")));
    }

    @Test
    void aPlayerWithdrawsTheirApplication() throws Exception {
        long application = created(call("POST", "/api/applications", PLAYER, "{\"openingId\":" + opening(0) + "}"));
        assertEquals(200, status("PUT", "/api/applications/" + application + "/withdraw", PLAYER, null));
        assertEquals(409, status("PUT", "/api/applications/" + application + "/accept", RECRUITER, null));
    }

    @Test
    void eventLogIsForAdminOnly() throws Exception {
        for (String path : List.of("/api/events", "/api/recruitment/events")) {
            assertEquals(403, status("GET", path, PLAYER, null));
            assertEquals(403, status("GET", path, RECRUITER, null));
            assertEquals(200, status("GET", path, ADMIN, null));
        }
        assertEquals(200, status("GET", "/api/recruitment/stats/players/p2", PLAYER, null));
    }
}
