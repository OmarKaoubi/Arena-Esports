package com.esport.match_tournament_service.messaging;

import java.time.Instant;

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