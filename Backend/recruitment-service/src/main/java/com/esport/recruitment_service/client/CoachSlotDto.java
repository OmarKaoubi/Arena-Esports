package com.esport.recruitment_service.client;

import java.time.LocalDateTime;

/** Champs utiles de SlotResponse (coaching-service). */
public record CoachSlotDto(
        Long id,
        String coachId,
        LocalDateTime startAt,
        LocalDateTime endAt,
        boolean booked
) {
}
