package com.esport.match_tournament_service;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.ActiveProfiles;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Date;
import java.util.List;
import java.util.Map;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** End-to-end API test on H2 (profile "demo"): no MySQL, RabbitMQ or Eureka needed. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(MatchTournamentApiTest.JwtTestConfig.class)
class MatchTournamentApiTest {

    static final KeyPair KEYS = generateKeys();

    static KeyPair generateKeys() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(2048);
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Remplace la validation Keycloak par une clé de test : même chaîne de sécurité, tokens signés localement. */
    @TestConfiguration
    static class JwtTestConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return NimbusJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
        }
    }

    static String token(String user, String... roles) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(user).claim("preferred_username", user)
                .claim("realm_access", Map.of("roles", List.of(roles)))
                .expirationTime(new Date(System.currentTimeMillis() + 600_000)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner((RSAPrivateKey) KEYS.getPrivate()));
        return jwt.serialize();
    }

    private String organizer;

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        if (organizer == null) organizer = token("organizer", "ORGANIZER", "PLAYER");
        return send(method, path, body, organizer);
    }

    private HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long idOf(HttpResponse<String> r) {
        var m = java.util.regex.Pattern.compile("\"id\":(\\d+)").matcher(r.body());
        assertTrue(m.find(), r.body());
        return Long.parseLong(m.group(1));
    }

    @Test
    void securityAndPagination() throws Exception {
        assertEquals(401, send("GET", "/api/tournaments", null, null).statusCode(), "no token");
        assertEquals(401, send("GET", "/api/tournaments", null, "garbage").statusCode(), "bad token");
        String player = token("player", "PLAYER");
        assertEquals(200, send("GET", "/api/tournaments", null, player).statusCode(), "player can read");
        assertEquals(403, send("POST", "/api/tournaments", "{\"name\":\"X\",\"gameId\":1}", player).statusCode(),
                "player cannot write");
        assertEquals(200, send("GET", "/actuator/health", null, null).statusCode(), "health is public");

        for (int i = 0; i < 3; i++) {
            assertEquals(201, send("POST", "/api/tournaments", "{\"name\":\"Page cup " + i + "\",\"gameId\":3}").statusCode());
        }
        var page = send("GET", "/api/tournaments?size=2&page=0&q=page%20cup", null, player);
        assertTrue(page.body().contains("\"size\":2") && page.body().contains("\"totalElements\":3")
                && page.body().contains("\"totalPages\":2"), page.body());
        assertTrue(send("GET", "/api/stats", null, player).body().contains("\"tournaments\":"));
        assertEquals(400, send("GET", "/api/tournaments?status=NOPE", null, player).statusCode());
    }

    @Test
    void fullLifecycleWithEloAndErrors() throws Exception {
        var t = send("POST", "/api/tournaments",
                "{\"name\":\"Cup\",\"gameId\":7,\"maxParticipants\":2}");
        assertEquals(201, t.statusCode());
        long tid = idOf(t);

        String match = "{\"tournamentId\":" + tid + ",\"gameId\":7,\"firstPlayerId\":1,\"secondPlayerId\":2,\"round\":1}";
        assertEquals(409, send("POST", "/api/matches", match).statusCode(), "tournament still DRAFT");
        assertEquals(200, send("PUT", "/api/tournaments/" + tid + "/open", null).statusCode());

        assertEquals(400, send("POST", "/api/matches",
                "{\"gameId\":7,\"firstPlayerId\":1,\"secondPlayerId\":1}").statusCode(), "same player -> 400, not 500");
        assertEquals(400, send("POST", "/api/matches",
                match.replace("\"gameId\":7", "\"gameId\":8")).statusCode(), "wrong game for tournament");
        assertEquals(400, send("POST", "/api/matches", "{bad json").statusCode());

        var m = send("POST", "/api/matches", match);
        assertEquals(201, m.statusCode());
        long mid = idOf(m);
        assertEquals(409, send("POST", "/api/matches",
                match.replace("\"secondPlayerId\":2", "\"secondPlayerId\":3")).statusCode(), "maxParticipants=2");

        assertEquals(409, send("PUT", "/api/matches/" + mid + "/finish",
                "{\"firstPlayerScore\":2,\"secondPlayerScore\":1}").statusCode(), "not LIVE yet");
        assertEquals(200, send("PUT", "/api/matches/" + mid + "/start", null).statusCode());
        assertEquals(400, send("PUT", "/api/matches/" + mid + "/finish",
                "{\"firstPlayerScore\":1,\"secondPlayerScore\":1}").statusCode(), "draw -> 400");
        assertEquals(409, send("PUT", "/api/tournaments/" + tid + "/finish", null).statusCode(), "match still LIVE");

        var done = send("PUT", "/api/matches/" + mid + "/finish", "{\"firstPlayerScore\":2,\"secondPlayerScore\":1}");
        assertEquals(200, done.statusCode());
        assertTrue(done.body().contains("\"winnerId\":1"));
        assertEquals(409, send("PUT", "/api/matches/" + mid + "/finish",
                "{\"firstPlayerScore\":2,\"secondPlayerScore\":1}").statusCode());

        var board = send("GET", "/api/ratings?gameId=7", null);
        assertTrue(board.body().contains("\"elo\":1016") && board.body().contains("\"elo\":984"), board.body());
        assertEquals(404, send("GET", "/api/ratings/players/99?gameId=7", null).statusCode());

        assertEquals(200, send("PUT", "/api/tournaments/" + tid + "/finish", null).statusCode());
        assertEquals(409, send("PUT", "/api/tournaments/" + tid + "/cancel", null).statusCode());
        assertEquals(404, send("GET", "/api/tournaments/9999", null).statusCode());
    }
}
