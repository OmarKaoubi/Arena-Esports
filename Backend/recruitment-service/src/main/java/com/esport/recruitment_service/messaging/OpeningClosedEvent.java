package com.esport.recruitment_service.messaging;

import java.time.Instant;

/** Routing key opening.closed : l'offre n'accepte plus de candidatures. */
public record OpeningClosedEvent(Long openingId, Long organizationId, Long gameId, Instant closedAt) {
}
