package com.esport.recruitment_service.client;

/** Classement d'un joueur renvoyé par match-tournament-service (GET /api/ratings/players/{id}?gameId=). */
public record PlayerRatingDto(String playerId, Long gameId, Integer elo,
                              Integer matchesPlayed, Integer wins, Integer losses) {
}
