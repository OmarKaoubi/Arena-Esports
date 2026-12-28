package com.esport.coaching.dto;

import java.util.Map;

/** Tableau de bord de l'administrateur. */
public record AdminStatsResponse(
        long totalOffers,
        long activeOffers,
        long totalBookings,
        Map<String, Long> bookingsByStatus,   // ex : {"PENDING": 2, "CONFIRMED": 1, ...}
        long totalFeedbacks,
        Double averageRating,                 // note moyenne de la plateforme (null si aucun avis)
        long totalProgressNotes
) {
}