package com.esport.recruitment_service.messaging;

import java.time.Instant;

/**
 * Contrat de l'événement publié par match-tournament-service (routing key match.finished).
 * Copie locale du contrat : Recruitment ne dépend d'aucune classe de l'autre projet.
 */
public record MatchFinishedEvent(
        Long matchId,
        Long tournamentId,
        Long gameId,
        String firstPlayerId,
        String secondPlayerId,
        Integer firstPlayerScore,
        Integer secondPlayerScore,
        String winnerId,
        String loserId,
        Instant finishedAt
) {
}
