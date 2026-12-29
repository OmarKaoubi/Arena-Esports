package com.esport.match_tournament_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record MatchRequest(
        Long tournamentId,
        @NotNull Long gameId,
        @NotBlank String firstPlayerId,
        @NotBlank String secondPlayerId,
        Integer round,
        LocalDateTime scheduledAt
) {
}
