package com.esport.match_tournament_service.messaging;

import java.time.Instant;

/** Événement publié (via l'outbox) quand un match se termine. Consommé par rating-service. */
public record MatchFinishedEvent(
        Long matchId,
        Long tournamentId,
        Long gameId,
        String firstPlayerId,
        String firstPlayerName,
        String secondPlayerId,
        String secondPlayerName,
        Integer firstPlayerScore,
        Integer secondPlayerScore,
        String winnerId,
        String loserId,
        Instant finishedAt
) {
}
