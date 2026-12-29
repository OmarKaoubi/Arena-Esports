package com.esport.match_tournament_service.dto;

import com.esport.match_tournament_service.entity.Match;
import com.esport.match_tournament_service.enums.MatchStatus;

import java.time.LocalDateTime;
import java.util.Map;

public record MatchResponse(
        Long id,
        Long tournamentId,
        String tournamentName,
        Long gameId,
        String firstPlayerId,
        String firstPlayerName,
        String secondPlayerId,
        String secondPlayerName,
        Integer firstPlayerScore,
        Integer secondPlayerScore,
        String winnerId,
        Integer round,
        LocalDateTime scheduledAt,
        MatchStatus status
) {
    public static MatchResponse from(Match m, Map<String, String> names) {
        return new MatchResponse(
                m.getId(),
                m.getTournament() == null ? null : m.getTournament().getId(),
                m.getTournament() == null ? null : m.getTournament().getName(),
                m.getGameId(),
                m.getFirstPlayerId(), names.getOrDefault(m.getFirstPlayerId(), m.getFirstPlayerId()),
                m.getSecondPlayerId(), names.getOrDefault(m.getSecondPlayerId(), m.getSecondPlayerId()),
                m.getFirstPlayerScore(),
                m.getSecondPlayerScore(),
                m.getWinnerId(),
                m.getRound(),
                m.getScheduledAt(),
                m.getStatus()
        );
    }
}
