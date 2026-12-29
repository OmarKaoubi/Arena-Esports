package com.esport.match_tournament_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record TournamentRequest(
        @NotBlank String name,
        @NotNull Long gameId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        @Positive Integer maxParticipants
) {
}