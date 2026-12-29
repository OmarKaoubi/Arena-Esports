package com.esport.match_tournament_service.messaging;

import java.time.Instant;

/** Compte supprimé : coaching annule ses séances à venir, recruitment retire ses candidatures et ferme ses offres. */
public record PlayerDeletedEvent(String playerId, Instant occurredAt) {
}
