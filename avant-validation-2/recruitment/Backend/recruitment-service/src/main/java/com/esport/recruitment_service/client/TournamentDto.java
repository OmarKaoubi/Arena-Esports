package com.esport.recruitment_service.client;

/** Vue réduite d'un tournoi renvoyé par match-tournament-service (GET /api/tournaments/{id}). */
public record TournamentDto(Long id, String name, Long gameId, String status) {
}
