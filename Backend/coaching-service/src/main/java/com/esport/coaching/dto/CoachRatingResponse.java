package com.esport.coaching.dto;

import java.util.List;

/** Note moyenne d'un coach + la liste de ses avis (affichage public). */
public record CoachRatingResponse(
        String coachId,
        Double averageRating,     // null si aucun avis
        int totalReviews,
        List<FeedbackResponse> feedbacks
) {
}