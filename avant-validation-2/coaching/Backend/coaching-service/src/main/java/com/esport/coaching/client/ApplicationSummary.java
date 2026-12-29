package com.esport.coaching.client;

/** Ce que renvoie recruitment-service (Yasmine) : GET /api/applications?playerId=... (champs utiles seulement). */
public record ApplicationSummary(
        Long id,
        Long openingId,
        String playerId,
        String status      // PENDING, ACCEPTED, REJECTED...
) {
}