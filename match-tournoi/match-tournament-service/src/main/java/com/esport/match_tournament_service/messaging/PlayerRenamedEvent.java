package com.esport.match_tournament_service.messaging;

import java.time.Instant;

/** Nom affiché d'un joueur modifié (ou anonymisé) : rating-service met à jour son classement. */
public record PlayerRenamedEvent(String playerId, String displayName, Instant occurredAt) {
}
