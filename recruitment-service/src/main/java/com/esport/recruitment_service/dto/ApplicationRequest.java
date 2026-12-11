package com.esport.recruitment_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationRequest(
        @NotNull Long openingId,
        @NotNull Long playerId,
        @Size(max = 1000) String message
) {
}
