package com.esport.recruitment_service.messaging;

import java.time.Instant;

/** Routing key application.submitted : un joueur vient de postuler. */
public record ApplicationSubmittedEvent(
        Long applicationId,
        Long openingId,
        Long organizationId,
        Long gameId,
        String playerId,
        String recruiterId,
        String openingTitle,
        Instant submittedAt
) {
}
