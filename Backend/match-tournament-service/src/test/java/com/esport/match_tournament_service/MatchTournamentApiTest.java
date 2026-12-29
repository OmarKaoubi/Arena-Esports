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
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test bout en bout sur H2 (profil "test") : vrais JWT signés localement, vraie chaîne de sécurité. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({MatchTournamentApiTest.JwtTestConfig.class, MatchTournamentApiTest.StubDirectoryConfig.class})
class MatchTournamentApiTest {

    static final KeyPair KEYS = generateKeys();
    static final JsonMapper JSON = JsonMapper.builder().build();

    static KeyPair generateKeys() {
        try {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(2048);
            return g.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @TestConfiguration
    static class JwtTestConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return NimbusJwtDecoder.withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
        }
    }

    /** Faux annuaire Keycloak : enregistre les appels, pas de réseau. */
    static class StubUserDirectory implements com.esport.match_tournament_service.identity.UserDirectory {
        final java.util.List<String> calls = new java.util.concurrent.CopyOnWriteArrayList<>();
        final java.util.Map<String, java.util.Set<String>> roles = new java.util.concurrent.ConcurrentHashMap<>();
        volatile boolean down;

        private void check() {
            if (down) throw new com.esport.match_tournament_service.identity.IdentityProviderException("down", null);
        }
        @Override public void setEnabled(String id, boolean enabled) { check(); calls.add((enabled ? "enable " : "disable ") + id); }
        @Override public void logout(String id) { check(); calls.add("logout " + id); }
        @Override public void delete(String id) { check(); calls.add("delete " + id); }
        @Override public java.util.Set<String> realmRoles(String id) { check(); return roles.getOrDefault(id, java.util.Set.of("PLAYER")); }
    }

    @TestConfiguration
    static class StubDirectoryConfig {
        @Bean
        @org.springframework.context.annotation.Primary
        StubUserDirectory stubUserDirectory() {
            return new StubUserDirectory();
        }
    }

    @org.springframework.beans.factory.annotation.Autowired
    StubUserDirectory directory;

    /** sub = identifiant du joueur, comme dans un token Keycloak. */
    static String token(String sub, String name, String... roles) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(sub).claim("preferred_username", sub).claim("name", name)
                .claim("realm_access", Map.of("roles", List.of(roles)))
                .expirationTime(new Date(System.currentTimeMillis() + 600_000)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner((RSAPrivateKey) KEYS.getPrivate()));
        return jwt.serialize();
    }

    @Value("${local.server.port}")
    int port;

    @org.springframework.beans.factory.annotation.Autowired
    com.esport.match_tournament_service.outbox.OutboxRepository outbox;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> call(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> r) {
        return JSON.readTree(r.body());
    }

    private void expect(int status, HttpResponse<String> r) {
        assertEquals(status, r.statusCode(), r.body());
    }

    @org.springframework.beans.factory.annotation.Autowired
    com.esport.match_tournament_service.notification.NotificationService notifications;

    /** Événement stream.started : les autres participants des tournois du joueur sont prévenus, une seule fois. */
    @Test
    void streamStartedNotifiesTheOtherParticipantsOnce() throws Exception {
        String org = token("st-org", "Stream Orga", "ORGANIZER", "PLAYER");
        String streamer = token("st-1", "Streameuse", "PLAYER");
        String rival = token("st-2", "Rival", "PLAYER");
        String outsider = token("st-3", "Hors Tournoi", "PLAYER");
        for (String t : new String[]{org, streamer, rival, outsider}) call("GET", "/api/me", null, t);
        for (String name : new String[]{"Coupe Stream A", "Coupe Stream B"}) {      // deux tournois en commun : une seule alerte
            long id = json(call("POST", "/api/tournaments", "{\"name\":\"" + name + "\",\"gameId\":1}", org)).get("id").asLong();
            expect(200, call("PUT", "/api/tournaments/" + id + "/open", null, org));
            assertEquals(2, call("POST", "/api/tournaments/" + id + "/register", null, streamer).statusCode() / 100);
            assertEquals(2, call("POST", "/api/tournaments/" + id + "/register", null, rival).statusCode() / 100);
        }
        // corps réel de l'événement : les champs inconnus sont ignorés
        var event = JSON.readValue("{\"eventId\":\"e\",\"eventType\":\"StreamStarted\",\"version\":1,\"streamId\":\"s-1\",\"streamerId\":\"st-1\","
                + "\"title\":\"Finale\",\"game\":{\"code\":\"valorant\",\"name\":\"Valorant\"},\"platform\":\"NATIVE\",\"startedAt\":\"2026-12-28T18:00:00Z\"}",
                com.esport.match_tournament_service.messaging.StreamStartedEvent.class);
        assertEquals(1, notifications.streamStarted(event));
        assertEquals(0, notifications.streamStarted(event));                        // livré deux fois

        JsonNode page = json(call("GET", "/api/me/notifications", null, rival));
        assertEquals(1, page.get("unread").asInt());
        assertEquals("STREAM_STARTED", page.get("items").get(0).get("type").asText());
        assertEquals("s-1", page.get("items").get(0).get("streamId").asText());
        assertTrue(page.get("items").get(0).get("title").asText().contains("Streameuse"));
        assertEquals(0, json(call("GET", "/api/me/notifications", null, streamer)).get("unread").asInt());
        assertEquals(0, json(call("GET", "/api/me/notifications", null, outsider)).get("unread").asInt());

        // joueur inconnu de la plateforme : ignoré
        assertEquals(0, notifications.streamStarted(new com.esport.match_tournament_service.messaging.StreamStartedEvent("s-2", "inconnu", "X")));
    }

    /** Événements coaching.* : la bonne personne est prévenue, une seule fois par étape. */
    @Test
    void coachingEventsNotifyTheRightPersonOnce() throws Exception {
        String coach = token("co-1", "Coach Anis", "COACH", "PLAYER");
        String player = token("co-2", "Elève Rim", "PLAYER");
        for (String t : new String[]{coach, player}) call("GET", "/api/me", null, t);
        // corps réel de l'événement : les champs inconnus sont ignorés
        var booked = JSON.readValue("{\"bookingId\":7,\"coachId\":\"co-1\",\"playerId\":\"co-2\",\"offerId\":1,\"offerTitle\":\"Aim\","
                + "\"startAt\":\"2026-12-30T18:00:00\",\"price\":30.00,\"occurredAt\":\"2026-12-28T18:00:00Z\"}",
                com.esport.match_tournament_service.messaging.CoachingEvent.class);
        assertTrue(notifications.coaching("coaching.booked", booked));
        assertTrue(!notifications.coaching("coaching.booked", booked));                 // livré deux fois
        assertTrue(notifications.coaching("coaching.confirmed", booked));
        assertTrue(!notifications.coaching("coaching.inconnu", booked));
        for (String by : new String[]{"PLAYER", "COACH"}) {
            assertTrue(notifications.coaching("coaching.cancelled", new com.esport.match_tournament_service.messaging.CoachingEvent(
                    7L, "co-1", "co-2", null, null, by, "Empêchement")));
        }

        JsonNode forCoach = json(call("GET", "/api/me/notifications", null, coach));
        assertEquals(2, forCoach.get("unread").asInt());
        assertEquals("COACHING_CANCELLED_BY_PLAYER", forCoach.get("items").get(0).get("type").asText());
        assertEquals("COACHING_BOOKED", forCoach.get("items").get(1).get("type").asText());
        assertTrue(forCoach.get("items").get(1).get("title").asText().contains("Elève Rim"));
        JsonNode forPlayer = json(call("GET", "/api/me/notifications", null, player));
        assertEquals(2, forPlayer.get("unread").asInt());
        assertEquals("COACHING_CANCELLED", forPlayer.get("items").get(0).get("type").asText());
        assertTrue(forPlayer.get("items").get(1).get("message").asText().contains("Coach Anis"));
    }

    /** application.submitted prévient le recruteur, offer.accepted le joueur, une seule fois. */
    @Test
    void recruitmentEventsNotifyTheRightPersonOnce() throws Exception {
        String recruiter = token("re-1", "Salma Recrute", "RECRUITER", "PLAYER");
        String player = token("re-2", "Joueur Aziz", "PLAYER");
        for (String t : new String[]{recruiter, player}) call("GET", "/api/me", null, t);
        // corps réels des événements : les champs inconnus sont ignorés
        var type = com.esport.match_tournament_service.messaging.RecruitmentEvent.class;
        var submitted = JSON.readValue("{\"applicationId\":5,\"openingId\":3,\"organizationId\":1,\"gameId\":1,\"playerId\":\"re-2\","
                + "\"recruiterId\":\"re-1\",\"openingTitle\":\"Mid laner\",\"submittedAt\":\"2026-12-29T18:00:00Z\"}", type);
        var accepted = JSON.readValue("{\"applicationId\":5,\"openingId\":3,\"organizationId\":1,\"gameId\":1,\"playerId\":\"re-2\","
                + "\"openingTitle\":\"Mid laner\",\"acceptedAt\":\"2026-12-29T18:05:00Z\"}", type);
        assertTrue(notifications.recruitment("application.submitted", submitted));
        assertTrue(!notifications.recruitment("application.submitted", submitted));    // livré deux fois
        assertTrue(notifications.recruitment("offer.accepted", accepted));
        assertTrue(!notifications.recruitment("offer.inconnu", accepted));

        JsonNode forRecruiter = json(call("GET", "/api/me/notifications", null, recruiter));
        assertEquals(1, forRecruiter.get("unread").asInt());
        assertEquals("APPLICATION_RECEIVED", forRecruiter.get("items").get(0).get("type").asText());
        assertTrue(forRecruiter.get("items").get(0).get("title").asText().contains("Joueur Aziz"));
        JsonNode forPlayer = json(call("GET", "/api/me/notifications", null, player));
        assertEquals(1, forPlayer.get("unread").asInt());
        assertEquals("APPLICATION_ACCEPTED", forPlayer.get("items").get(0).get("type").asText());
        assertTrue(forPlayer.get("items").get(0).get("message").asText().contains("Mid laner"));
    }

    @Test
    void security() throws Exception {
        String player = token("p-sec", "Sec Player", "PLAYER");
        // VISITOR (anonyme) : lecture seule des données publiques
        expect(200, call("GET", "/api/tournaments", null, null));
        expect(200, call("GET", "/api/matches", null, null));
        expect(200, call("GET", "/api/players", null, null));
        expect(200, call("GET", "/api/stats", null, null));
        expect(401, call("GET", "/api/me", null, null));                       // profil : connexion requise
        expect(401, call("POST", "/api/tournaments", "{\"name\":\"X\",\"gameId\":1}", null));
        expect(401, call("POST", "/api/tournaments/1/register", null, null));  // s'inscrire : connexion requise
        expect(401, call("DELETE", "/api/tournaments/1", null, null));
        assertTrue(!json(call("GET", "/api/tournaments", null, null)).has("error"));
        expect(401, call("GET", "/api/tournaments", null, "garbage"));         // un token invalide reste refusé
        expect(200, call("GET", "/api/tournaments", null, player));
        expect(403, call("POST", "/api/tournaments", "{\"name\":\"X\",\"gameId\":1}", player));
        expect(403, call("DELETE", "/api/tournaments/1", null, player));
        expect(200, call("GET", "/actuator/health", null, null));
        expect(400, call("GET", "/api/tournaments?status=NOPE", null, player));
    }

    @Test
    void realPlayersRegisterAndPlayAFullBracket() throws Exception {
        String org = token("org-1", "Olivia Organizer", "ORGANIZER", "PLAYER");
        String admin = token("adm-1", "Adam Admin", "ADMIN", "ORGANIZER", "PLAYER");
        String[] names = {"Alice Martin", "Bruno Costa", "Chloe Diaz", "Dylan Evans", "Emma Fox"};
        String[] ids = {"u-alice", "u-bruno", "u-chloe", "u-dylan", "u-emma"};
        String[] tokens = new String[5];
        for (int i = 0; i < 5; i++) {
            tokens[i] = token(ids[i], names[i], "PLAYER");
            JsonNode me = json(call("GET", "/api/me", null, tokens[i]));
            assertEquals(ids[i], me.get("id").asText());
            assertEquals(names[i], me.get("displayName").asText());
        }

        // --- tournoi à 4 places
        var created = call("POST", "/api/tournaments", "{\"name\":\"Real Cup\",\"gameId\":9,\"maxParticipants\":4}", org);
        expect(201, created);
        long tid = json(created).get("id").asLong();
        expect(409, call("POST", "/api/tournaments/" + tid + "/register", null, tokens[0]));   // encore DRAFT
        expect(200, call("PUT", "/api/tournaments/" + tid + "/open", null, org));

        for (int i = 0; i < 4; i++) expect(200, call("POST", "/api/tournaments/" + tid + "/register", null, tokens[i]));
        expect(409, call("POST", "/api/tournaments/" + tid + "/register", null, tokens[0]));   // déjà inscrit
        var full = call("POST", "/api/tournaments/" + tid + "/register", null, tokens[4]);
        expect(409, full);
        assertTrue(full.body().contains("complet"), full.body());

        JsonNode t = json(call("GET", "/api/tournaments/" + tid, null, tokens[0]));
        assertEquals(4, t.get("participantCount").asInt());
        assertTrue(t.get("registered").asBoolean());
        assertTrue(!json(call("GET", "/api/tournaments/" + tid, null, tokens[4])).get("registered").asBoolean());
        assertEquals(4, json(call("GET", "/api/tournaments/" + tid + "/participants", null, tokens[0])).size());

        // --- un match ne peut opposer que des inscrits
        expect(409, call("POST", "/api/matches", "{\"tournamentId\":" + tid + ",\"gameId\":9,\"firstPlayerId\":\"u-alice\",\"secondPlayerId\":\"u-emma\"}", org));
        expect(400, call("POST", "/api/matches", "{\"tournamentId\":" + tid + ",\"gameId\":9,\"firstPlayerId\":\"u-alice\",\"secondPlayerId\":\"u-alice\"}", org));
        expect(403, call("POST", "/api/tournaments/" + tid + "/bracket", null, tokens[0]));    // joueur : interdit

        // --- bracket automatique : 4 joueurs -> 2 demi-finales
        var bracket = call("POST", "/api/tournaments/" + tid + "/bracket", null, org);
        expect(201, bracket);
        JsonNode round1 = json(bracket);
        assertEquals(2, round1.size());
        assertTrue(round1.get(0).get("firstPlayerName").asText().contains(" "), "les matchs portent des noms de joueurs");
        expect(409, call("POST", "/api/tournaments/" + tid + "/bracket", null, org));          // déjà généré
        expect(409, call("DELETE", "/api/tournaments/" + tid + "/register", null, tokens[0])); // a des matchs

        for (JsonNode m : round1) {
            long mid = m.get("id").asLong();
            expect(200, call("PUT", "/api/matches/" + mid + "/start", null, org));
            expect(400, call("PUT", "/api/matches/" + mid + "/finish", "{\"firstPlayerScore\":1,\"secondPlayerScore\":1}", org));
            var done = call("PUT", "/api/matches/" + mid + "/finish", "{\"firstPlayerScore\":2,\"secondPlayerScore\":0}", org);
            expect(200, done);
            assertEquals(m.get("firstPlayerId").asText(), json(done).get("winnerId").asText());
        }

        // --- tour suivant : la finale
        var next = call("POST", "/api/tournaments/" + tid + "/next-round", null, org);
        expect(201, next);
        assertEquals(1, json(next).size());
        assertEquals(2, json(next).get(0).get("round").asInt());
        long finalId = json(next).get(0).get("id").asLong();
        expect(409, call("POST", "/api/tournaments/" + tid + "/next-round", null, org));       // finale pas jouée
        expect(200, call("PUT", "/api/matches/" + finalId + "/start", null, org));
        expect(200, call("PUT", "/api/matches/" + finalId + "/finish", "{\"firstPlayerScore\":3,\"secondPlayerScore\":1}", org));
        var after = call("POST", "/api/tournaments/" + tid + "/next-round", null, org);
        expect(409, after);
        assertTrue(after.body().contains("final"), after.body());
        expect(200, call("PUT", "/api/tournaments/" + tid + "/finish", null, org));

        // --- les 3 matchs terminés ont chacun écrit un événement dans l'outbox (même transaction),
        //     avec les vrais noms ; l'ELO est calculé plus tard, de façon asynchrone, par rating-service
        var pending = outbox.findBySentAtIsNullOrderByIdAsc(PageRequest.of(0, 100));
        assertTrue(pending.size() >= 3, "événements en attente : " + pending.size());
        var last = pending.get(pending.size() - 1);
        assertEquals("match.finished", last.getRoutingKey());
        JsonNode payload = JSON.readTree(last.getPayload());
        assertEquals(finalId, payload.get("matchId").asLong());
        assertTrue(payload.get("firstPlayerName").asText().contains(" "), "l'événement porte des noms de joueurs");
        assertEquals(payload.get("winnerId").asText(), payload.get("firstPlayerId").asText());

        // --- profil et historique ; rating-service est absent des tests : le profil se dégrade (notes vides), sans erreur
        String champion = payload.get("winnerId").asText();
        JsonNode profile = json(call("GET", "/api/players/" + champion, null, null));       // visiteur autorisé
        assertEquals(1, profile.get("tournamentsJoined").asInt());
        assertEquals(0, profile.get("ratings").size());
        var history = json(call("GET", "/api/matches?playerId=" + champion, null, tokens[0]));
        assertEquals(2, history.get("totalElements").asInt());
        assertTrue(json(call("GET", "/api/players?q=alice", null, tokens[0])).get("totalElements").asInt() >= 1);
        expect(404, call("GET", "/api/players/inconnu", null, tokens[0]));

        // --- suppression : réservée à l'admin, impossible avec des matchs terminés
        expect(403, call("DELETE", "/api/tournaments/" + tid, null, org));
        expect(409, call("DELETE", "/api/tournaments/" + tid, null, admin));
        var draft = call("POST", "/api/tournaments", "{\"name\":\"Brouillon\",\"gameId\":9}", org);
        long did = json(draft).get("id").asLong();
        expect(403, call("DELETE", "/api/tournaments/" + did, null, org));
        expect(204, call("DELETE", "/api/tournaments/" + did, null, admin));
        expect(404, call("GET", "/api/tournaments/" + did, null, org));

        // --- pagination et statistiques
        var page = json(call("GET", "/api/tournaments?size=1&page=0", null, tokens[0]));
        assertEquals(1, page.get("size").asInt());
        JsonNode stats = json(call("GET", "/api/stats", null, tokens[0]));
        assertTrue(stats.get("players").asInt() >= 5);
    }

    @Test
    void everyRoleCanEditItsOwnProfileAndNobodyElses() throws Exception {
        for (String[] u : new String[][]{{"pf-player", "PLAYER"}, {"pf-org", "ORGANIZER"}, {"pf-admin", "ADMIN"}}) {
            String tk = token(u[0], "Nom Keycloak " + u[0], u[1]);
            call("GET", "/api/me", null, tk);
            var r = call("PUT", "/api/me", "{\"displayName\":\"  Nouveau " + u[1] + "  \",\"bio\":\"Je joue la nuit\"}", tk);
            expect(200, r);
            assertEquals("Nouveau " + u[1], json(r).get("displayName").asText());      // espaces retirés
            // le nom choisi n'est pas écrasé par celui de Keycloak à la connexion suivante
            JsonNode again = json(call("GET", "/api/me", null, tk));
            assertEquals("Nouveau " + u[1], again.get("displayName").asText());
            assertEquals("Je joue la nuit", again.get("bio").asText());
            JsonNode pub = json(call("GET", "/api/players/" + u[0], null, null));      // visible aussi d'un visiteur
            assertEquals("Nouveau " + u[1], pub.get("displayName").asText());
            assertEquals("Je joue la nuit", pub.get("bio").asText());
            expect(400, call("PUT", "/api/me", "{\"displayName\":\"   \"}", tk));   // nom vide refusé
            expect(400, call("PUT", "/api/me", "{\"displayName\":\"x\"}", tk));     // trop court
        }
        expect(401, call("PUT", "/api/me", "{\"displayName\":\"Pirate\"}", null));   // visiteur : interdit
        // la bio est facultative et s'efface
        String tk = token("pf-player", "x", "PLAYER");
        expect(200, call("PUT", "/api/me", "{\"displayName\":\"Sans bio\"}", tk));
        assertTrue(json(call("GET", "/api/me", null, tk)).get("bio").isNull());
    }

    private HttpResponse<byte[]> upload(byte[] file, String token) throws Exception {
        String boundary = "----avatartest";
        var out = new java.io.ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes());
        out.write(file);
        out.write(("\r\n--" + boundary + "--\r\n").getBytes());
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/me/avatar"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    @Test
    void everyRoleCanChooseUploadAndResetItsAvatar() throws Exception {
        byte[] png = new byte[2000];
        png[0] = (byte) 0x89; png[1] = 'P'; png[2] = 'N'; png[3] = 'G'; png[4] = 0x0D; png[5] = 0x0A; png[6] = 0x1A; png[7] = 0x0A;
        for (String[] u : new String[][]{{"av-player", "PLAYER"}, {"av-org", "ORGANIZER"}, {"av-admin", "ADMIN"}}) {
            String tk = token(u[0], "Avatar " + u[1], u[1]);
            // galerie
            var r = call("PUT", "/api/me/avatar", "{\"preset\":\"av-07\"}", tk);
            expect(200, r);
            assertEquals("av-07", json(r).get("avatar").asText());
            assertEquals("av-07", json(call("GET", "/api/players/avatars", null, null)).get(u[0]).asText());   // public
            expect(400, call("PUT", "/api/me/avatar", "{\"preset\":\"av-99\"}", tk));
            expect(400, call("PUT", "/api/me/avatar", "{\"preset\":\"../../etc/passwd\"}", tk));
            // image téléversée
            var up = upload(png, tk);
            assertEquals(200, up.statusCode(), new String(up.body()));
            assertTrue(JSON.readTree(up.body()).get("avatar").asText().startsWith("custom:"));
            var img = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/players/" + u[0] + "/avatar")).build(),
                    HttpResponse.BodyHandlers.ofByteArray());          // visible d'un visiteur
            assertEquals(200, img.statusCode());
            assertEquals("image/png", img.headers().firstValue("Content-Type").orElse(""));
            assertEquals(2000, img.body().length);
            // réinitialisation
            expect(200, call("DELETE", "/api/me/avatar", null, tk));
            assertTrue(!json(call("GET", "/api/players/avatars", null, null)).has(u[0]));
            expect(404, call("GET", "/api/players/" + u[0] + "/avatar", null, null));
        }
        String tk = token("av-player", "x", "PLAYER");
        assertEquals(400, upload("<svg onload=alert(1)/>".getBytes(), tk).statusCode());     // pas une image raster
        assertEquals(400, upload(new byte[0], tk).statusCode());
        byte[] big = new byte[350 * 1024]; big[0] = (byte) 0x89; big[1] = 'P'; big[2] = 'N'; big[3] = 'G';
        assertEquals(400, upload(big, tk).statusCode());                                       // plus de 300 Ko
        expect(401, call("PUT", "/api/me/avatar", "{\"preset\":\"av-01\"}", null));            // visiteur : interdit
        assertEquals(401, upload(png, null).statusCode());
    }

    @Test
    void adminCanBlockUnblockAndDeleteAccounts() throws Exception {
        String admin = token("ad-1", "Admin Un", "ADMIN", "ORGANIZER", "PLAYER");
        String org = token("ad-org", "Orga Un", "ORGANIZER", "PLAYER");
        String victim = token("v-1", "Victime Un", "PLAYER");
        String other = token("v-2", "Victime Deux", "PLAYER");
        for (String t : new String[]{admin, org, victim, other}) call("GET", "/api/me", null, t);

        // --- réservé à l'admin
        expect(403, call("GET", "/api/admin/users", null, org));
        expect(403, call("PUT", "/api/admin/users/v-1/block", null, victim));
        expect(401, call("GET", "/api/admin/users", null, null));
        var list = call("GET", "/api/admin/users?q=victime", null, admin);
        expect(200, list);
        assertEquals(2, json(list).get("totalElements").asInt());
        assertEquals("ACTIVE", json(list).get("content").get(0).get("status").asText());

        // --- garde-fous : soi-même, un autre admin, un inconnu
        expect(409, call("PUT", "/api/admin/users/ad-1/block", null, admin));
        directory.roles.put("ad-org", java.util.Set.of("ADMIN", "ORGANIZER", "PLAYER"));
        var protectedAdmin = call("DELETE", "/api/admin/users/ad-org", null, admin);
        expect(409, protectedAdmin);
        assertTrue(protectedAdmin.body().contains("administrateur"), protectedAdmin.body());
        directory.roles.remove("ad-org");
        expect(404, call("PUT", "/api/admin/users/inconnu/block", null, admin));

        // --- blocage : Keycloak désactivé + sessions coupées + le jeton encore valide est refusé
        expect(200, call("GET", "/api/tournaments", null, victim));
        var blocked = call("PUT", "/api/admin/users/v-1/block", null, admin);
        expect(200, blocked);
        assertEquals("BLOCKED", json(blocked).get("status").asText());
        assertTrue(directory.calls.contains("disable v-1") && directory.calls.contains("logout v-1"), directory.calls.toString());
        var refused = call("GET", "/api/tournaments", null, victim);
        expect(403, refused);
        assertTrue(refused.body().contains("bloqué"), refused.body());
        expect(403, call("GET", "/api/me", null, victim));
        // la gateway lit ce statut pour refuser le compte dans tous les microservices
        assertEquals("BLOCKED", json(call("GET", "/internal/accounts/v-1/status", null, null)).get("status").asText());
        assertEquals("ACTIVE", json(call("GET", "/internal/accounts/v-2/status", null, null)).get("status").asText());
        expect(200, call("GET", "/api/tournaments", null, other));                              // les autres ne sont pas touchés
        expect(200, call("GET", "/api/tournaments", null, null));                               // un visiteur non plus
        // --- déblocage
        expect(409, call("PUT", "/api/admin/users/v-2/unblock", null, admin));                  // pas bloqué
        expect(200, call("PUT", "/api/admin/users/v-1/unblock", null, admin));
        assertTrue(directory.calls.contains("enable v-1"));
        expect(200, call("GET", "/api/me", null, victim));

        // --- Keycloak en panne : rien n'est modifié
        directory.down = true;
        expect(502, call("PUT", "/api/admin/users/v-1/block", null, admin));
        directory.down = false;
        expect(200, call("GET", "/api/me", null, victim));                                      // toujours actif

        // --- suppression refusée tant que le joueur a des matchs à jouer
        long tid = json(call("POST", "/api/tournaments", "{\"name\":\"Cup Suppr\",\"gameId\":6,\"maxParticipants\":2}", org)).get("id").asLong();
        call("PUT", "/api/tournaments/" + tid + "/open", null, org);
        expect(200, call("POST", "/api/tournaments/" + tid + "/register", null, victim));
        expect(200, call("POST", "/api/tournaments/" + tid + "/register", null, other));
        expect(201, call("POST", "/api/tournaments/" + tid + "/bracket", null, org));
        var pending = call("DELETE", "/api/admin/users/v-1", null, admin);
        expect(409, pending);
        assertTrue(pending.body().contains("planifiés ou en direct"), pending.body());
        // on annule le tournoi (matchs annulés) : la suppression devient possible
        expect(200, call("PUT", "/api/tournaments/" + tid + "/cancel", null, org));
        long open = json(call("POST", "/api/tournaments", "{\"name\":\"Cup Ouvert\",\"gameId\":6,\"maxParticipants\":8}", org)).get("id").asLong();
        call("PUT", "/api/tournaments/" + open + "/open", null, org);
        expect(200, call("POST", "/api/tournaments/" + open + "/register", null, victim));

        var deleted = call("DELETE", "/api/admin/users/v-1", null, admin);
        expect(200, deleted);
        assertEquals("DELETED", json(deleted).get("status").asText());
        assertEquals("Joueur supprimé", json(deleted).get("displayName").asText());
        assertTrue(json(deleted).get("email").isNull());
        assertTrue(directory.calls.contains("delete v-1"));
        // anonymisé, retiré du tournoi ouvert, absent de la liste publique, historique conservé
        assertEquals(0, json(call("GET", "/api/tournaments/" + open, null, org)).get("participantCount").asInt());
        assertEquals(0, json(call("GET", "/api/players?q=victime+un", null, null)).get("totalElements").asInt());
        assertEquals("Joueur supprimé", json(call("GET", "/api/players/v-1", null, null)).get("displayName").asText());
        assertEquals(1, json(call("GET", "/api/matches?playerId=v-1", null, null)).get("totalElements").asInt());
        expect(403, call("GET", "/api/me", null, victim));                                       // plus d'accès
        expect(409, call("DELETE", "/api/admin/users/v-1", null, admin));                        // déjà supprimé
        // l'événement de renommage part dans l'outbox pour rating-service
        assertTrue(outbox.findBySentAtIsNullOrderByIdAsc(PageRequest.of(0, 500)).stream()
                .anyMatch(e -> e.getRoutingKey().equals("player.renamed") && e.getPayload().contains("Joueur supprimé")));
        // … et la suppression pour coaching et recruitment
        assertTrue(outbox.findBySentAtIsNullOrderByIdAsc(PageRequest.of(0, 500)).stream()
                .anyMatch(e -> e.getRoutingKey().equals("player.deleted") && e.getPayload().contains("\"v-1\"")));
    }

    @Test
    void bracketNeedsAPowerOfTwo() throws Exception {
        String org = token("org-2", "Olga Organizer", "ORGANIZER");
        long tid = json(call("POST", "/api/tournaments", "{\"name\":\"Odd\",\"gameId\":8}", org)).get("id").asLong();
        call("PUT", "/api/tournaments/" + tid + "/open", null, org);
        for (String u : new String[]{"o1", "o2", "o3"}) {
            String tk = token(u, "Joueur " + u, "PLAYER");
            expect(200, call("POST", "/api/tournaments/" + tid + "/register", null, tk));
        }
        var r = call("POST", "/api/tournaments/" + tid + "/bracket", null, org);
        expect(409, r);
        assertTrue(r.body().contains("2, 4, 8, 16"), r.body());
        // un organisateur peut ajouter / retirer un joueur
        String tk4 = token("o4", "Joueur o4", "PLAYER");
        call("GET", "/api/me", null, tk4);
        expect(200, call("POST", "/api/tournaments/" + tid + "/participants/o4", null, org));
        expect(201, call("POST", "/api/tournaments/" + tid + "/bracket", null, org));
    }

    private long match(JsonNode round, int i) {
        return round.get(i).get("id").asLong();
    }

    private void play(long matchId, String org) throws Exception {
        expect(200, call("PUT", "/api/matches/" + matchId + "/start", null, org));
        expect(200, call("PUT", "/api/matches/" + matchId + "/finish", "{\"firstPlayerScore\":2,\"secondPlayerScore\":0}", org));
    }

    /** Un match annulé ne bloque plus le bracket : le match qui le remplace reprend sa place. */
    @Test
    void aCancelledBracketMatchCanBeReplayed() throws Exception {
        String org = token("org-3", "Oscar Organizer", "ORGANIZER");
        long tid = json(call("POST", "/api/tournaments", "{\"name\":\"Replay\",\"gameId\":7}", org)).get("id").asLong();
        call("PUT", "/api/tournaments/" + tid + "/open", null, org);
        for (String u : new String[]{"r1", "r2", "r3", "r4"}) {
            String tk = token(u, "Joueur " + u, "PLAYER");
            expect(200, call("POST", "/api/tournaments/" + tid + "/register", null, tk));
        }
        JsonNode semis = json(call("POST", "/api/tournaments/" + tid + "/bracket", null, org));

        // tirage fait : plus d'inscription spontanée (le joueur n'aurait aucun match)
        var late = call("POST", "/api/tournaments/" + tid + "/register", null, token("r5", "Joueur r5", "PLAYER"));
        expect(409, late);
        assertTrue(late.body().contains("tirés au sort"), late.body());

        expect(200, call("PUT", "/api/matches/" + match(semis, 0) + "/cancel", null, org));
        play(match(semis, 1), org);
        var blocked = call("POST", "/api/tournaments/" + tid + "/next-round", null, org);
        expect(409, blocked);
        assertTrue(blocked.body().contains("annulé"), blocked.body());

        // le même match est recréé (joueurs dans l'autre sens) puis joué
        String a = semis.get(0).get("firstPlayerId").asText();
        String b = semis.get(0).get("secondPlayerId").asText();
        var replay = call("POST", "/api/matches", "{\"tournamentId\":" + tid + ",\"gameId\":7,\"round\":1,\"firstPlayerId\":\"" + b
                + "\",\"secondPlayerId\":\"" + a + "\"}", org);
        expect(201, replay);
        play(json(replay).get("id").asLong(), org);

        JsonNode fin = json(call("POST", "/api/tournaments/" + tid + "/next-round", null, org));
        assertEquals(1, fin.size());
        assertEquals(b, fin.get(0).get("firstPlayerId").asText(), "le match rejoué garde sa place dans le bracket");
        assertEquals(semis.get(1).get("firstPlayerId").asText(), fin.get(0).get("secondPlayerId").asText());
        play(match(fin, 0), org);
        expect(200, call("PUT", "/api/tournaments/" + tid + "/finish", null, org));
    }

    /** Une erreur du client reçoit un code 4xx, pas « 500 Unexpected error ». */
    @Test
    void clientMistakesAreNotServerErrors() throws Exception {
        String org = token("org-4", "Otto Organizer", "ORGANIZER");
        expect(400, call("GET", "/api/tournaments?sort=nimporte", null, null));
        expect(400, call("GET", "/api/matches?sort=nimporte,desc", null, null));
        expect(404, call("GET", "/api/tournaments/1/inconnu", null, null));
        expect(405, call("PUT", "/api/tournaments", "{}", org));
        expect(400, call("GET", "/api/matches/abc", null, null));
    }

    @Test
    void aBlockedAccountCannotBeRegisteredByAnOrganizer() throws Exception {
        String org = token("org-5", "Orla Organizer", "ORGANIZER");
        String admin = token("adm-5", "Ada Admin", "ADMIN");
        call("GET", "/api/me", null, token("blocked-1", "Joueur bloque", "PLAYER"));
        long tid = json(call("POST", "/api/tournaments", "{\"name\":\"Blocage\",\"gameId\":7}", org)).get("id").asLong();
        call("PUT", "/api/tournaments/" + tid + "/open", null, org);
        expect(200, call("PUT", "/api/admin/users/blocked-1/block", null, admin));
        expect(409, call("POST", "/api/tournaments/" + tid + "/participants/blocked-1", null, org));
    }

    /** Catalogue : lecture publique, écriture par l'administrateur, règles de suppression et d'utilisation. */
    @Test
    void gameCatalogueIsPublicAndManagedByTheAdministrator() throws Exception {
        String admin = token("gm-admin", "Admin", "ADMIN");
        String org = token("gm-org", "Orga", "ORGANIZER");
        JsonNode games = json(call("GET", "/api/games", null, null));
        assertEquals(10, games.size());
        assertEquals("VALORANT", json(call("GET", "/api/games/valorant", null, null)).get("name").asText());
        assertEquals("League of Legends", json(call("GET", "/api/games/1", null, null)).get("name").asText());
        assertTrue(json(call("GET", "/api/games/2/items", null, null)).size() > 20);
        expect(404, call("GET", "/api/games/inconnu", null, null));

        String game = "{\"slug\":\"test-game\",\"name\":\"Test\",\"publisher\":\"P\",\"developer\":\"D\",\"releaseYear\":2020,\"categories\":\"FPS, Sport\","
                + "\"teamFormat\":\"1 contre 1\",\"tagline\":\"T\",\"description\":\"D\",\"accent\":\"#ffffff\",\"active\":%s}";
        expect(401, call("POST", "/api/games", game.formatted(true), null));
        expect(403, call("POST", "/api/games", game.formatted(true), org));
        var created = call("POST", "/api/games", game.formatted(true), admin);
        expect(201, created);
        long id = json(created).get("id").asLong();
        assertTrue(id > 10);
        assertEquals("Sport", json(created).get("categories").get(1).asText());
        expect(409, call("POST", "/api/games", game.formatted(true), admin));                                      // même adresse
        expect(400, call("PUT", "/api/games/" + id, game.formatted(true).replace("#ffffff", "blanc"), admin));

        String item = "{\"kind\":\"SKIN\",\"name\":\"Skin\",\"imageUrl\":\"%s\"}";
        expect(400, call("POST", "/api/games/" + id + "/items", item.formatted("javascript:alert(1)"), admin));
        var added = call("POST", "/api/games/" + id + "/items", item.formatted("/games/x.svg"), admin);
        expect(201, added);
        expect(409, call("POST", "/api/games/" + id + "/items", item.formatted("/games/x.svg"), admin));
        expect(404, call("DELETE", "/api/games/1/items/" + json(added).get("id").asLong(), null, admin));          // élément d'un autre jeu

        String tournament = "{\"name\":\"Jeu inconnu\",\"gameId\":%d}";
        expect(400, call("POST", "/api/tournaments", tournament.formatted(999), org));
        expect(200, call("PUT", "/api/games/" + id, game.formatted(false), admin));                                // retiré du catalogue
        expect(400, call("POST", "/api/tournaments", tournament.formatted(id), org));
        expect(200, call("PUT", "/api/games/" + id, game.formatted(true), admin));
        long t = json(call("POST", "/api/tournaments", tournament.formatted(id), org)).get("id").asLong();
        expect(409, call("DELETE", "/api/games/" + id, null, admin));                                              // utilisé
        expect(204, call("DELETE", "/api/tournaments/" + t, null, admin));
        expect(204, call("DELETE", "/api/games/" + id, null, admin));
    }

    @Test
    void newsCiteTheirSourceAndProblemDetailsDescribeErrors() throws Exception {
        String admin = token("ar-admin", "Admin", "ADMIN");
        JsonNode news = json(call("GET", "/api/articles?kind=NEWS&size=50", null, null));
        assertEquals(8, news.get("totalElements").asInt());
        news.get("content").forEach(a -> assertTrue(a.get("sourceUrl").asText().startsWith("https://")));
        assertEquals(1, json(call("GET", "/api/articles?kind=GUIDE&gameId=2", null, null)).get("totalElements").asInt());

        String article = "{\"kind\":\"%s\",\"title\":\"T\",\"summary\":\"S\",\"body\":\"B\",\"sourceName\":\"NexusPlay\"}";
        var refused = call("POST", "/api/articles", article.formatted("NEWS"), admin);
        expect(400, refused);
        assertEquals("application/problem+json", refused.headers().firstValue("Content-Type").orElse(""));
        for (String field : new String[]{"type", "title", "status", "detail", "instance", "message"}) {
            assertTrue(field.equals("type") || json(refused).has(field), refused.body());
        }
        var created = call("POST", "/api/articles", article.formatted("GUIDE"), admin);
        expect(201, created);
        expect(403, call("DELETE", "/api/articles/" + json(created).get("id").asLong(), null, token("ar-p", "P", "PLAYER")));
        expect(204, call("DELETE", "/api/articles/" + json(created).get("id").asLong(), null, admin));
    }

    @Test
    void openApiIsPublicAndHidesInternalEndpoints() throws Exception {
        var docs = call("GET", "/v3/api-docs", null, null);
        expect(200, docs);
        assertTrue(docs.body().contains("bearerFormat") && docs.body().contains("/api/tournaments/{id}/register"));
        assertTrue(!docs.body().contains("/internal/"));
    }
}
