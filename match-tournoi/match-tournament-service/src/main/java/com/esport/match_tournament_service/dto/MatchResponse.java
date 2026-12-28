package com.esport.match_tournament_service.dto;

import com.esport.match_tournament_service.entity.Match;
import com.esport.match_tournament_service.enums.MatchStatus;

import java.time.LocalDateTime;

public record MatchResponse(
        Long id,
        Long tournamentId,
        Long gameId,
        Long firstPlayerId,
        Long secondPlayerId,
        Integer firstPlayerScore,
        Integer secondPlayerScore,
        Long winnerId,
        Integer round,
        LocalDateTime scheduledAt,
        MatchStatus status
) {

    public static MatchResponse from(Match match) {
        return new MatchResponse(
                match.getId(),
                match.getTournament() == null ? null : match.getTournament().getId(),
                match.getGameId(),
                match.getFirstPlayerId(),
                match.getSecondPlayerId(),
                match.getFirstPlayerScore(),
                match.getSecondPlayerScore(),
                match.getWinnerId(),
                match.getRound(),
                match.getScheduledAt(),
                match.getStatus()
        );
    }
}