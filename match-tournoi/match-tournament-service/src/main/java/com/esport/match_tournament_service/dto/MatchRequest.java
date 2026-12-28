package com.esport.match_tournament_service.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record MatchRequest(
        Long tournamentId,
        @NotNull Long gameId,
        @NotNull Long firstPlayerId,
        @NotNull Long secondPlayerId,
        Integer round,
        LocalDateTime scheduledAt
) {
}