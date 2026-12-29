package com.esport.recruitment_service.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public record OpeningRequest(
        @NotNull Long organizationId,
        @NotNull Long gameId,
        Long tournamentId,
        @NotBlank String title,
        String description,
        String requiredRole,
        @PositiveOrZero Integer minElo,
        String region,
        @FutureOrPresent LocalDate deadline
) {
}
