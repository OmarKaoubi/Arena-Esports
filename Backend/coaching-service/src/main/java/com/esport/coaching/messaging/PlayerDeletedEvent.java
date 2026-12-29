package com.esport.coaching.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/** Message publié par match-tournament-service (clé "player.deleted") quand un administrateur supprime un compte. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PlayerDeletedEvent(String playerId, Instant occurredAt) {}
