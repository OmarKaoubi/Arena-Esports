package com.esport.recruitment_service.messaging;

import java.time.Instant;

/** Message publié par match-tournament-service (clé "player.deleted") quand un administrateur supprime un compte. */
public record PlayerDeletedEvent(String playerId, Instant occurredAt) {
}
