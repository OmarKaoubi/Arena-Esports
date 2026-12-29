package com.esport.recruitment_service.messaging;

import java.time.Instant;
import java.time.LocalDate;

/** Routing key opening.published : une offre vient d'être ouverte (coaching et match-tournament peuvent la consommer). */
public record OpeningPublishedEvent(
        Long openingId,
        Long organizationId,
        Long gameId,
        Long tournamentId,
        String title,
        String requiredRole,
        Integer minElo,
        String region,
        LocalDate deadline,
        Instant publishedAt
) {
}
