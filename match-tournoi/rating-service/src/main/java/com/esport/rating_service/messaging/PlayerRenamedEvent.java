package com.esport.rating_service.messaging;

import java.time.Instant;

/** Contrat de l'événement publié par match-tournament-service quand un nom affiché change (ou est anonymisé). */
public record PlayerRenamedEvent(String playerId, String displayName, Instant occurredAt) {
}
