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
        Long firstPlayerId,
        Long secondPlayerId,
        Integer firstPlayerScore,
        Integer secondPlayerScore,
        Long winnerId,
        Long loserId,
        Instant finishedAt
) {
}
