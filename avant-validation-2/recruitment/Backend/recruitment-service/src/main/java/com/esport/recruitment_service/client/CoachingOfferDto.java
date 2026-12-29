package com.esport.recruitment_service.client;

import java.math.BigDecimal;

/** Champs utiles de OfferResponse (coaching-service). Les autres champs sont ignorés. */
public record CoachingOfferDto(
        Long id,
        String coachId,
        Long gameId,
        String title,
        String level,
        BigDecimal price,
        Integer durationMinutes,
        boolean active
) {
}
