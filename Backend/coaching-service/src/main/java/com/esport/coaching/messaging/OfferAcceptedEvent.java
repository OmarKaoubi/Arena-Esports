package com.esport.coaching.messaging;

import java.time.Instant;

/** Message publié par recruitment-service (Yasmine) avec la clé "offer.accepted". */
public record OfferAcceptedEvent(
        Long applicationId,
        Long openingId,
        Long organizationId,
        Long gameId,
        String playerId,
        Instant acceptedAt
) {
}