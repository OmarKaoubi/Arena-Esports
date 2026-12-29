package com.esport.coaching.dto;

import com.esport.coaching.entity.Feedback;

import java.time.LocalDateTime;

/** Un avis renvoyé par l'API. */
public record FeedbackResponse(
        Long id,
        Long bookingId,
        String playerId,
        String playerName,      // ⬇️ NOUVEAU
        String coachId,
        Integer rating,
        String comment,
        LocalDateTime createdAt
) {
    public static FeedbackResponse from(Feedback f) {
        return new FeedbackResponse(
                f.getId(),
                f.getBookingId(),
                f.getPlayerId(),
                f.getPlayerName(),
                f.getCoachId(),
                f.getRating(),
                f.getComment(),
                f.getCreatedAt()
        );
    }
}