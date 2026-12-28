package com.esport.match_tournament_service.dto;

import java.time.Instant;
import java.util.List;

public record PlayerProfileResponse(
        String id,
        String username,
        String displayName,
        String bio,
        Instant memberSince,
        long tournamentsJoined,
        List<RatingResponse> ratings
) {
}
