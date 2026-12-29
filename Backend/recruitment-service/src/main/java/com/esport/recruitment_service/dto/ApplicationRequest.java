package com.esport.recruitment_service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationRequest(
        @NotNull Long openingId,
        /** Facultatif quand la sécurité est active : le joueur est celui du jeton. */
        @Size(max = 64) String playerId,
        @Size(max = 1000) String message
) {
}
