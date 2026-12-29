package com.esport.match_tournament_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record FinishMatchRequest(
        @NotNull @PositiveOrZero Integer firstPlayerScore,
        @NotNull @PositiveOrZero Integer secondPlayerScore
) {
}