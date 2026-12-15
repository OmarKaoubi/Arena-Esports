package com.esport.coaching.dto;

import com.esport.coaching.entity.ProgressNote;

import java.time.LocalDateTime;

/** Une fiche de progression renvoyée par l'API. */
public record ProgressNoteResponse(
        Long id,
        Long bookingId,
        String playerId,
        String coachId,
        String strengths,
        String toImprove,
        String nextGoal,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProgressNoteResponse from(ProgressNote n) {
        return new ProgressNoteResponse(
                n.getId(),
                n.getBookingId(),
                n.getPlayerId(),
                n.getCoachId(),
                n.getStrengths(),
                n.getToImprove(),
                n.getNextGoal(),
                n.getCreatedAt(),
                n.getUpdatedAt()
        );
    }
}