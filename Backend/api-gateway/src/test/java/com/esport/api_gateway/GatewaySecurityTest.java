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
    void coachingIsPublicForReadingOffersOnly() throws Exception {
        for (String path : new String[]{"/api/coaching/offers?gameId=1", "/api/coaching/coaches/c-1/slots", "/api/coaching/coaches/c-1/feedbacks"}) {
            assertNotEquals(401, call("GET", path).statusCode(), path);
        }
        assertEquals(401, call("GET", "/api/coaching/bookings/me").statusCode());
        assertEquals(401, call("GET", "/api/coaching/admin/stats").statusCode());
        assertEquals(401, call("POST", "/api/coaching/offers").statusCode());
        assertEquals(401, call("POST", "/api/coaching/bookings").statusCode());
        assertEquals(401, call("PATCH", "/api/coaching/bookings/1/confirm").statusCode());
    }

    @Test
    void storeCatalogueIsPublicButCoinsAreNot() throws Exception {
        for (String path : new String[]{"/api/store/items", "/api/store/items/1", "/api/inventory/player/p-1/equipped"}) {
            assertNotEquals(401, call("GET", path).statusCode(), path);
        }
        for (String path : new String[]{"/api/inventory/player/p-1", "/api/wallets", "/api/wallets/player/p-1", "/api/wallets/admin/wallets"}) {
            assertEquals(401, call("GET", path).statusCode(), path);
        }
        assertEquals(401, call("POST", "/api/inventory/purchase").statusCode());
        assertEquals(401, call("PUT", "/api/wallets/player/p-1/credit").statusCode());
        assertEquals(401, call("POST", "/api/store/items").statusCode());
    }

    @Test
    void openingsArePublicButApplicationsAreNot() throws Exception {
        for (String path : new String[]{"/api/openings", "/api/openings?gameId=1", "/api/openings/1"}) {
            assertNotEquals(401, call("GET", path).statusCode(), path);
        }
        for (String path : new String[]{"/api/openings/1/ecosystem", "/api/applications", "/api/applications?playerId=p-1",
                "/api/recruitment/events", "/api/recruitment/stats/players/p-1"}) {
            assertEquals(401, call("GET", path).statusCode(), path);
        }
        assertEquals(401, call("POST", "/api/openings").statusCode());
        assertEquals(401, call("POST", "/api/applications").statusCode());
        assertEquals(401, call("PUT", "/api/applications/1/accept").statusCode());
        assertEquals(401, call("DELETE", "/api/openings/1").statusCode());
    }

    @Test
    void internalApisNeverPassThroughTheGateway() throws Exception {
        for (String path : new String[]{"/internal/mediamtx/auth", "/stream-service/internal/mediamtx/auth",
                "/wallet-service/internal/wallets/player/p-1/credit"}) {
            assertEquals(401, call("POST", path).statusCode(), path);
        }
    }

    @Test
    void fallbackAnswersWithAClearServiceUnavailable() throws Exception {
        var r = call("GET", "/fallback/rating-service");
        assertEquals(503, r.statusCode());
        assertTrue(r.body().contains("momentanément indisponible"), r.body());
    }

    @Test
    void trainingIsPublicForReadingExceptPlans() throws Exception {
        for (String path : new String[]{"/api/training/players?q=a", "/api/training/organisations", "/api/games", "/api/articles"}) {
            assertNotEquals(401, call("GET", path).statusCode(), path);
        }
        assertEquals(401, call("GET", "/api/training/players/p-1/training-plans").statusCode());
        assertEquals(401, call("POST", "/api/training/players/p-1/training-plans?game_id=1").statusCode());
        assertEquals(401, call("POST", "/api/training/organisations").statusCode());
        assertEquals(401, call("POST", "/api/games").statusCode());
        assertEquals(401, call("DELETE", "/api/ratings/players/p-1?gameId=1").statusCode());
    }

    @Test
    void refusalsAndOutagesUseProblemDetails() throws Exception {
        var refused = call("GET", "/api/me");
        assertEquals("application/problem+json", refused.headers().firstValue("Content-Type").orElse(""));
        assertTrue(refused.body().contains("\"status\":401") && refused.body().contains("\"instance\":\"/api/me\""), refused.body());

        var down = call("GET", "/api/store/items");           // aucun service dans le registre
        assertEquals(503, down.statusCode());
        assertEquals("application/problem+json", down.headers().firstValue("Content-Type").orElse(""));
        assertTrue(down.body().contains("store-inventory-service"), down.body());
    }

    @Test
    void swaggerListsEveryMicroservice() throws Exception {
        var config = call("GET", "/v3/api-docs/swagger-config");
        assertEquals(200, config.statusCode());
        for (String service : new String[]{"match-tournament", "rating", "stream", "smart-training", "coaching", "wallet", "store-inventory", "recruitment"}) {
            assertTrue(config.body().contains("/" + service + "-service/v3/api-docs"), service);
        }
        assertNotEquals(401, call("GET", "/wallet-service/v3/api-docs").statusCode());
        assertEquals(401, call("GET", "/wallet-service/api/wallets").statusCode());
    }
}
