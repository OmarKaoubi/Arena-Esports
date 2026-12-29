package com.esport.recruitment_service.messaging;

import java.time.Instant;

public record OfferAcceptedEvent(
        Long applicationId,
        Long openingId,
        Long organizationId,
        Long gameId,
        String playerId,
        String openingTitle,
        Instant acceptedAt
) {
}
