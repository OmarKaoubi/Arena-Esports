package com.esport.recruitment_service.dto;

import com.esport.recruitment_service.entity.PlayerStats;

import java.time.LocalDateTime;

public record PlayerStatsResponse(
        String playerId,
        Long gameId,
        Integer matchesPlayed,
        Integer wins,
        Integer losses,
        LocalDateTime updatedAt
) {
    public static PlayerStatsResponse from(PlayerStats s) {
        return new PlayerStatsResponse(s.getPlayerId(), s.getGameId(), s.getMatchesPlayed(),
                s.getWins(), s.getLosses(), s.getUpdatedAt());
    }
}
