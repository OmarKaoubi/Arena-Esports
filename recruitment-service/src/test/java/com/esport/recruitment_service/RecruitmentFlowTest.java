package com.esport.recruitment_service;

import com.esport.recruitment_service.client.PlayerClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecruitmentFlowTest {

    /** player-service n'est pas lancé pendant le test : on simule le client Feign. */
    @MockitoBean
    private PlayerClient playerClient;

    @Value("${local.server.port}")
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> call(String method, String path, String body) throws Exception {
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, publisher)
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private long idOf(HttpResponse<String> response) {
        Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(response.body());
        assertTrue(m.find(), "no id in " + response.body());
        return Long.parseLong(m.group(1));
    }

    @Test
    void fullRecruitmentFlow() throws Exception {
        String deadline = LocalDate.now().plusDays(30).toString();
        String openingJson = """
                {"organizationId": 1, "gameId": 1, "title": "Sniper recherche",
                 "description": "Equipe pro", "requiredRole": "SNIPER",
                 "minElo": 1000, "region": "EU", "deadline": "%s"}
                """.formatted(deadline);

        // 1. create opening
        HttpResponse<String> created = call("POST", "/api/openings", openingJson);
        assertEquals(201, created.statusCode());
        assertTrue(created.body().contains("\"status\":\"OPEN\""));
        long openingId = idOf(created);

        // 2. validation error
        assertEquals(400, call("POST", "/api/openings", "{\"organizationId\": 1, \"gameId\": 1}").statusCode());

        // 3. read
        assertEquals(200, call("GET", "/api/openings/" + openingId, null).statusCode());
        assertEquals(404, call("GET", "/api/openings/9999", null).statusCode());
        assertEquals(200, call("GET", "/api/openings?gameId=1&status=OPEN", null).statusCode());

        // 4. update while OPEN
        String updated = openingJson.replace("Sniper recherche", "Sniper recherche v2");
        HttpResponse<String> upd = call("PUT", "/api/openings/" + openingId, updated);
        assertEquals(200, upd.statusCode());
        assertTrue(upd.body().contains("Sniper recherche v2"));

        // 5. apply, duplicate, unknown opening
        String app1 = "{\"openingId\": " + openingId + ", \"playerId\": 101, \"message\": \"Je suis motive\"}";
        HttpResponse<String> applied = call("POST", "/api/applications", app1);
        assertEquals(201, applied.statusCode());
        assertTrue(applied.body().contains("\"status\":\"PENDING\""));
        long applicationId = idOf(applied);
        assertEquals(409, call("POST", "/api/applications", app1).statusCode());
        assertEquals(404, call("POST", "/api/applications",
                "{\"openingId\": 9999, \"playerId\": 101}").statusCode());

        // 6. accept then accept again
        HttpResponse<String> accepted = call("PUT", "/api/applications/" + applicationId + "/accept", null);
        assertEquals(200, accepted.statusCode());
        assertTrue(accepted.body().contains("\"status\":\"ACCEPTED\""));
        assertEquals(409, call("PUT", "/api/applications/" + applicationId + "/accept", null).statusCode());

        // 7. reject and withdraw
        HttpResponse<String> second = call("POST", "/api/applications",
                "{\"openingId\": " + openingId + ", \"playerId\": 102}");
        long secondId = idOf(second);
        assertEquals(200, call("PUT", "/api/applications/" + secondId + "/reject", null).statusCode());
        assertEquals(409, call("PUT", "/api/applications/" + secondId + "/withdraw", null).statusCode());

        HttpResponse<String> third = call("POST", "/api/applications",
                "{\"openingId\": " + openingId + ", \"playerId\": 103}");
        long thirdId = idOf(third);
        HttpResponse<String> withdrawn = call("PUT", "/api/applications/" + thirdId + "/withdraw", null);
        assertEquals(200, withdrawn.statusCode());
        assertTrue(withdrawn.body().contains("\"status\":\"WITHDRAWN\""));

        // 8. lists
        assertEquals(200, call("GET", "/api/applications?openingId=" + openingId, null).statusCode());
        assertEquals(200, call("GET", "/api/applications?playerId=101", null).statusCode());

        // 9. close opening : no more applications, no more update
        assertEquals(200, call("PUT", "/api/openings/" + openingId + "/close", null).statusCode());
        assertEquals(409, call("PUT", "/api/openings/" + openingId + "/close", null).statusCode());
        assertEquals(409, call("POST", "/api/applications",
                "{\"openingId\": " + openingId + ", \"playerId\": 104}").statusCode());
        assertEquals(409, call("PUT", "/api/openings/" + openingId, openingJson).statusCode());

        // 10. delete application and opening (cascade)
        assertEquals(204, call("DELETE", "/api/applications/" + thirdId, null).statusCode());
        assertEquals(204, call("DELETE", "/api/openings/" + openingId, null).statusCode());
        assertEquals(404, call("GET", "/api/openings/" + openingId, null).statusCode());
        assertEquals(404, call("GET", "/api/applications/" + applicationId, null).statusCode());
    }
}
