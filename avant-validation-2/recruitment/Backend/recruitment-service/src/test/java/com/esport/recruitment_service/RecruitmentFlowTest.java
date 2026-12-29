package com.esport.recruitment_service;

import com.esport.recruitment_service.client.CoachingClient;
import com.esport.recruitment_service.config.RabbitConfig;
import com.esport.recruitment_service.client.MatchTournamentClient;
import com.esport.recruitment_service.client.PlayerRatingDto;
import com.esport.recruitment_service.client.RatingClient;
import com.esport.recruitment_service.client.TournamentDto;
import com.esport.recruitment_service.messaging.MatchFinishedEvent;
import com.esport.recruitment_service.messaging.MatchFinishedListener;
import com.esport.recruitment_service.messaging.PlayerDeletedEvent;
import com.esport.recruitment_service.messaging.PlayerDeletedListener;
import com.esport.recruitment_service.repository.OpeningRepository;
import com.esport.recruitment_service.messaging.CoachingEventsListener;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.listener.AbstractMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.amqp.rabbit.listener.api.ChannelAwareMessageListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecruitmentFlowTest {

    /** Les autres microservices ne sont pas lancés pendant le test : on simule les clients Feign. */
    @MockitoBean
    private MatchTournamentClient matchClient;
    @MockitoBean
    private CoachingClient coachingClient;
    @MockitoBean
    private RatingClient ratingClient;

    @Autowired
    private MatchFinishedListener matchFinishedListener;
    @Autowired
    private PlayerDeletedListener playerDeletedListener;
    @Autowired
    private OpeningRepository openingRepository;
    @Autowired
    private CoachingEventsListener coachingEventsListener;
    @Autowired
    private RabbitListenerEndpointRegistry listeners;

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

    private String opening(long gameId, String tournamentId, int minElo) {
        return """
                {"organizationId": 1, "gameId": %d, %s "title": "Offre", "minElo": %d, "region": "EU", "deadline": "%s"}
                """.formatted(gameId, tournamentId == null ? "" : "\"tournamentId\": " + tournamentId + ",",
                minElo, LocalDate.now().plusDays(10));
    }

    @Test
    void syncTournamentIsValidatedThroughFeign() throws Exception {
        when(matchClient.getTournament(7L)).thenReturn(new TournamentDto(7L, "Cup", 1L, "OPEN"));
        when(matchClient.getTournament(9L)).thenReturn(new TournamentDto(9L, "Other", 2L, "OPEN"));

        HttpResponse<String> ok = call("POST", "/api/openings", opening(1, "7", 0));
        assertEquals(201, ok.statusCode());
        assertTrue(ok.body().contains("\"tournamentId\":7"));
        assertEquals(404, call("POST", "/api/openings", opening(1, "8", 0)).statusCode()); // inconnu
        assertEquals(400, call("POST", "/api/openings", opening(1, "9", 0)).statusCode()); // autre jeu
    }

    @Test
    void syncEligibilityUsesEloFromMatchService() throws Exception {
        long openingId = idOf(call("POST", "/api/openings", opening(1, null, 1000)));
        when(ratingClient.getPlayerRating("301", 1L)).thenReturn(new PlayerRatingDto("301", 1L, 500, 5, 1, 4));
        when(ratingClient.getPlayerRating("302", 1L)).thenReturn(new PlayerRatingDto("302", 1L, 1500, 9, 7, 2));

        assertEquals(409, call("POST", "/api/applications",
                "{\"openingId\": " + openingId + ", \"playerId\": 301}").statusCode());
        assertEquals(201, call("POST", "/api/applications",
                "{\"openingId\": " + openingId + ", \"playerId\": 302}").statusCode());
    }

    @Test
    void syncEcosystemSurvivesAnUnavailablePartner() throws Exception {
        long openingId = idOf(call("POST", "/api/openings", opening(1, null, 0)));
        when(coachingClient.listOffers()).thenThrow(new IllegalStateException("down"));

        HttpResponse<String> response = call("GET", "/api/openings/" + openingId + "/ecosystem", null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("coaching-service"));
        assertTrue(response.body().contains("\"available\":false"));
    }

    @Test
    void syncEcosystemAggregatesTournamentAndCoaching() throws Exception {
        when(matchClient.getTournament(7L)).thenReturn(new TournamentDto(7L, "Cup", 1L, "OPEN"));
        long openingId = idOf(call("POST", "/api/openings", opening(1, "7", 0)));
        when(coachingClient.listOffers()).thenReturn(java.util.List.of(
                new com.esport.recruitment_service.client.CoachingOfferDto(5L, "coach-uuid-1", 1L, "Coaching Valorant",
                        "ADVANCED", new java.math.BigDecimal("30"), 60, true),
                new com.esport.recruitment_service.client.CoachingOfferDto(6L, "coach-uuid-2", 2L, "Autre jeu",
                        "PRO", new java.math.BigDecimal("50"), 60, true)));
        when(coachingClient.freeSlots("coach-uuid-1")).thenReturn(java.util.List.of());

        HttpResponse<String> response = call("GET", "/api/openings/" + openingId + "/ecosystem", null);
        assertEquals(200, response.statusCode());
        String body = response.body();
        assertTrue(body.contains("match-tournament-service"));
        assertTrue(body.contains("coaching-service"));
        assertTrue(body.contains("Coaching Valorant"));
        assertFalse(body.contains("Autre jeu"));
    }

    @Test
    void asyncCoachingEventsAreRecorded() throws Exception {
        coachingEventsListener.handle("coaching.booked", "{\"bookingId\":1,\"playerId\":\"401\"}");

        String events = call("GET", "/api/events", null).body();
        assertTrue(events.contains("coaching.booked"));
        assertTrue(events.contains("coaching-service"));
    }

    /** Vrai chemin d'un message, conversion comprise : la classe de l'émetteur (en-tête __TypeId__) n'existe pas ici. */
    @Test
    void eventsOfOtherServicesReachTheLogWhateverTheirJavaClass() throws Exception {
        for (String[] m : new String[][]{
                {RabbitConfig.COACHING_EVENTS_QUEUE, "coaching.confirmed", "com.esport.coaching.messaging.CoachingEvents$CoachingConfirmed"},
                {RabbitConfig.AUDIT_QUEUE, "opening.closed", "com.esport.recruitment_service.messaging.OpeningClosedEvent"}}) {
            MessageProperties properties = new MessageProperties();
            properties.setContentType("application/json");
            properties.setReceivedRoutingKey(m[1]);
            properties.setHeader("__TypeId__", m[2]);
            var container = (AbstractMessageListenerContainer) listeners.getListenerContainers().stream()
                    .filter(c -> List.of(((AbstractMessageListenerContainer) c).getQueueNames()).contains(m[0])).findFirst().orElseThrow();
            ((ChannelAwareMessageListener) container.getMessageListener())
                    .onMessage(new Message("{\"id\":77}".getBytes(), properties), null);
            assertTrue(call("GET", "/api/events", null).body().contains(m[1]), m[1]);
        }
    }

    @Test
    void asyncDeletedAccountLeavesNothingPending() throws Exception {
        String opening = """
                {"organizationId": 1, "gameId": 1, "title": "Compte supprime", "requiredRole": "MID",
                 "minElo": 0, "region": "EU", "deadline": "%s"}
                """.formatted(LocalDate.now().plusDays(30));
        long kept = idOf(call("POST", "/api/openings", opening));
        long own = idOf(call("POST", "/api/openings", opening));
        var ofGone = openingRepository.findById(own).orElseThrow();
        ofGone.setRecruiterId("gone");
        openingRepository.save(ofGone);
        long pending = idOf(call("POST", "/api/applications", "{\"openingId\": " + kept + ", \"playerId\": \"gone\"}"));
        long other = idOf(call("POST", "/api/applications", "{\"openingId\": " + kept + ", \"playerId\": \"stays\"}"));

        for (int delivery = 0; delivery < 2; delivery++) {      // le message peut arriver deux fois
            playerDeletedListener.onPlayerDeleted(new PlayerDeletedEvent("gone", Instant.now()));
            assertTrue(call("GET", "/api/applications/" + pending, null).body().contains("\"status\":\"WITHDRAWN\""));
            assertTrue(call("GET", "/api/openings/" + own, null).body().contains("\"status\":\"CLOSED\""));
        }
        assertTrue(call("GET", "/api/applications/" + other, null).body().contains("\"status\":\"PENDING\""));
        assertTrue(call("GET", "/api/openings/" + kept, null).body().contains("\"status\":\"OPEN\""));
    }

    @Test
    void asyncMatchFinishedUpdatesPlayerStats() throws Exception {
        matchFinishedListener.onMatchFinished(new MatchFinishedEvent(
                1L, null, 5L, "201", "202", 3, 1, "201", "202", Instant.now()));
        matchFinishedListener.onMatchFinished(new MatchFinishedEvent(
                2L, null, 5L, "201", "202", 0, 2, "202", "201", Instant.now()));

        // livré une deuxième fois : compté une seule fois
        matchFinishedListener.onMatchFinished(new MatchFinishedEvent(
                2L, null, 5L, "201", "202", 0, 2, "202", "201", Instant.now()));

        HttpResponse<String> events = call("GET", "/api/events", null);
        assertEquals(200, events.statusCode());
        assertTrue(events.body().contains("match.finished"));

        HttpResponse<String> winner = call("GET", "/api/stats/players/201?gameId=5", null);
        assertEquals(200, winner.statusCode());
        assertTrue(winner.body().contains("\"matchesPlayed\":2"));
        assertTrue(winner.body().contains("\"wins\":1"));
        assertTrue(winner.body().contains("\"losses\":1"));
    }
}