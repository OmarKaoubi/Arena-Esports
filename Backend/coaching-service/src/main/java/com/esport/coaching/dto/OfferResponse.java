package com.esport.coaching.dto;

import com.esport.coaching.entity.CoachingOffer;
import com.esport.coaching.entity.OfferLevel;

import java.math.BigDecimal;
import java.time.Instant;

public record OfferResponse(
        Long id,
        String coachId,
        String coachName,          // ⬇️ NOUVEAU
        Long gameId,
        String title,
        String description,
        OfferLevel level,
        BigDecimal price,
        Integer durationMinutes,
        boolean active,
        Instant createdAt
) {
    public static OfferResponse from(CoachingOffer o) {
        return new OfferResponse(o.getId(), o.getCoachId(), o.getCoachName(), o.getGameId(), o.getTitle(),
                o.getDescription(), o.getLevel(), o.getPrice(), o.getDurationMinutes(),
                o.isActive(), o.getCreatedAt());
    }
}