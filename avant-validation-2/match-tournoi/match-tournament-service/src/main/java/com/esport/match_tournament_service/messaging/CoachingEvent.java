package com.esport.match_tournament_service.messaging;

import java.time.LocalDateTime;

/** Champs utiles ici des événements « coaching.* » du microservice Coaching ; ceux qu'un événement n'a pas sont null. */
public record CoachingEvent(Long bookingId, String coachId, String playerId, String offerTitle, LocalDateTime startAt,
                            String cancelledBy, String reason) {
}
