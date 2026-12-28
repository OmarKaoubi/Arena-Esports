package com.esport.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Règles d'accès de la gateway : le visiteur lit les données publiques, tout le reste exige un JWT. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "spring.cloud.gateway.server.webflux.discovery.locator.enabled=false"})
class GatewaySecurityTest {

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> call(String method, String path) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return http.send(r, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void visitorCanReadPublicDataButNothingElse() throws Exception {
        // lecture publique : pas de 401 (le service cible est absent ici : 5xx, mais jamais 401)
        for (String path : new String[]{"/api/tournaments", "/api/matches", "/api/ratings?gameId=1", "/api/players", "/api/stats"}) {
            assertNotEquals(401, call("GET", path).statusCode(), path);
        }
        // connexion exigée : profil, écritures, suppressions
        assertEquals(401, call("GET", "/api/me").statusCode());
        assertEquals(401, call("POST", "/api/tournaments").statusCode());
        assertEquals(401, call("POST", "/api/tournaments/1/register").statusCode());
        assertEquals(401, call("PUT", "/api/matches/1/finish").statusCode());
        assertEquals(401, call("DELETE", "/api/tournaments/1").statusCode());
    }

    @Test
    void streamIsPublicForReadingOnly() throws Exception {
        String id = "11111111-1111-1111-1111-111111111111";
        for (String path : new String[]{"/api/streams?status=LIVE", "/api/streams/" + id, "/api/streams/" + id + "/messages",
                "/api/streams/" + id + "/replays", "/api/replays/" + id + "/video", "/ws"}) {
            assertNotEquals(401, call("GET", path).statusCode(), path);
        }
        assertEquals(401, call("GET", "/api/streams/my-streams").statusCode());
        assertEquals(401, call("GET", "/api/streams/" + id + "/broadcast").statusCode());     // clé OBS
        assertEquals(401, call("POST", "/api/streams").statusCode());
        assertEquals(401, call("DELETE", "/api/replays/" + id).statusCode());
        assertEquals(401, call("GET", "/api/admin/streams").statusCode());
    }

    @Test
    void internalApisNeverPassThroughTheGateway() throws Exception {
        for (String path : new String[]{"/internal/mediamtx/auth", "/stream-service/internal/mediamtx/auth"}) {
            assertEquals(401, call("POST", path).statusCode(), path);
        }
    }

    @Test
    void fallbackAnswersWithAClearServiceUnavailable() throws Exception {
        var r = call("GET", "/fallback/rating-service");
        assertEquals(503, r.statusCode());
        assertTrue(r.body().contains("temporarily unavailable"), r.body());
    }
}
