package com.esport.match_tournament_service.dto;

/** Note ELO telle que renvoyée par rating-service (ce service ne possède plus ces données). */
public record RatingResponse(
        String playerId,
        String playerName,
        Long gameId,
        Integer elo,
        Integer matchesPlayed,
        Integer wins,
        Integer losses
) {
}
