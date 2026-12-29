package com.esport.rating_service;

import com.esport.rating_service.dto.RatingResponse;
import com.esport.rating_service.messaging.MatchFinishedEvent;
import com.esport.rating_service.service.RatingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/** Schéma créé par Flyway puis validé par Hibernate (ddl-auto=validate) : détecte une migration qui diverge des entités. */
@SpringBootTest
@ActiveProfiles("test")
class RatingServiceTest {

    @Autowired
    RatingService service;

    private static MatchFinishedEvent event(long matchId, long gameId, String winner, String loser) {
        return new MatchFinishedEvent(matchId, null, gameId, winner, "Name " + winner, loser, "Name " + loser,
                2, 0, winner, loser, Instant.now());
    }

    @Test
    void equalPlayersMoveBy16Points() {
        assertTrue(service.apply(event(1, 1, "a", "b")));
        RatingResponse w = service.getRating("a", 1L);
        RatingResponse l = service.getRating("b", 1L);
        assertEquals(1016, w.elo());
        assertEquals(984, l.elo());
        assertEquals(1, w.wins());
        assertEquals(1, l.losses());
        assertEquals(1, w.matchesPlayed());
        assertEquals("Name a", w.playerName());
    }

    @Test
    void sameMatchDeliveredTwiceIsAppliedOnce() {
        assertTrue(service.apply(event(10, 2, "c", "d")));
        assertFalse(service.apply(event(10, 2, "c", "d")));      // doublon (livraison « au moins une fois »)
        assertEquals(1016, service.getRating("c", 2L).elo());
        assertEquals(1, service.getRating("c", 2L).matchesPlayed());
    }

    @Test
    void upsetGivesMorePointsToUnderdog() {
        // e monte à ~1200 en battant f quelques fois, g (1000) bat ensuite e
        for (long m = 20; m < 40; m++) service.apply(event(m, 3, "e", "f"));
        int eloE = service.getRating("e", 3L).elo();
        service.apply(event(50, 3, "g", "e"));
        int gain = service.getRating("g", 3L).elo() - 1000;
        assertTrue(eloE > 1150);
        assertTrue(gain > 16, "l'outsider gagne plus de 16 points : " + gain);
    }

    @Test
    void renamedPlayerKeepsRatingUnderTheNewName() {
        service.apply(event(70, 5, "r1", "r2"));
        assertEquals(2, service.rename("r1", "Joueur supprimé") + service.rename("r2", "Nouveau Nom"));
        assertEquals("Joueur supprimé", service.getRating("r1", 5L).playerName());
        assertEquals("Nouveau Nom", service.getRating("r2", 5L).playerName());
        assertEquals(1016, service.getRating("r1", 5L).elo());                       // l'ELO est conservé
        assertEquals(0, service.rename("inconnu", "x"));
    }

    @Test
    void leaderboardAndBatch() {
        service.apply(event(60, 4, "h", "i"));
        var board = service.leaderboard(4L, 10);
        assertEquals("h", board.get(0).playerId());
        assertEquals(2, service.batch(4L, java.util.List.of("h", "i", "zzz")).size());
        assertTrue(service.batch(4L, java.util.List.of()).isEmpty());
        assertThrows(com.esport.rating_service.exception.ResourceNotFoundException.class, () -> service.getRating("zzz", 4L));
    }
}
