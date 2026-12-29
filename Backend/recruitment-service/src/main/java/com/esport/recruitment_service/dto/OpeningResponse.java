package com.esport.recruitment_service.dto;

import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.enums.OpeningStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record OpeningResponse(
        Long id,
        Long organizationId,
        String recruiterId,
        Long gameId,
        Long tournamentId,
        String title,
        String description,
        String requiredRole,
        Integer minElo,
        String region,
        LocalDate deadline,
        OpeningStatus status,
        LocalDateTime createdAt
) {
    public static OpeningResponse from(Opening o) {
        return new OpeningResponse(
                o.getId(),
                o.getOrganizationId(),
                o.getRecruiterId(),
                o.getGameId(),
                o.getTournamentId(),
                o.getTitle(),
                o.getDescription(),
                o.getRequiredRole(),
                o.getMinElo(),
                o.getRegion(),
                o.getDeadline(),
                o.getStatus(),
                o.getCreatedAt()
        );
    }
}
