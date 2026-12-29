package com.esport.recruitment_service.dto;

import com.esport.recruitment_service.entity.Application;
import com.esport.recruitment_service.enums.ApplicationStatus;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        Long openingId,
        String playerId,
        String message,
        ApplicationStatus status,
        LocalDateTime createdAt
) {
    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(
                a.getId(),
                a.getOpening().getId(),
                a.getPlayerId(),
                a.getMessage(),
                a.getStatus(),
                a.getCreatedAt()
        );
    }
}
