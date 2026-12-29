package com.esport.match_tournament_service.dto;

import java.util.Map;

public record StatsResponse(
        long tournaments,
        long matches,
        long players,
        Map<String, Long> tournamentsByStatus,
        Map<String, Long> matchesByStatus
) {
}
