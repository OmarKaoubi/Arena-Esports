package com.esport.match_tournament_service.dto;

import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.enums.TournamentStatus;

import java.time.LocalDateTime;

public record TournamentResponse(
        Long id,
        String name,
        Long gameId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Integer maxParticipants,
        TournamentStatus status
) {
    public static TournamentResponse from(Tournament t) {
        return new TournamentResponse(t.getId(), t.getName(), t.getGameId(), t.getStartDate(),
                t.getEndDate(), t.getMaxParticipants(), t.getStatus());
    }
}
