package com.esport.rating_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Première note d'un joueur sur un jeu (ex. niveau connu avant son arrivée sur la plateforme). */
public record RatingRequest(
        @NotBlank @Size(max = 64) String playerId,
        @NotBlank @Size(max = 120) String playerName,
        @NotNull Long gameId,
        @NotNull @Min(100) @Max(3000) Integer elo
) {
}
