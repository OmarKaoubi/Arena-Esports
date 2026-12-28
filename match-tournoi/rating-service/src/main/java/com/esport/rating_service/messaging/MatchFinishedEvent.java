package com.esport.rating_service.messaging;

import java.time.Instant;

/** Contrat de l'événement publié par match-tournament-service (copie volontaire : pas de code partagé entre services). */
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
