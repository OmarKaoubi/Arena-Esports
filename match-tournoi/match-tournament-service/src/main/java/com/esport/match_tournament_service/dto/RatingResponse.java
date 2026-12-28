package com.esport.match_tournament_service.dto;

import com.esport.match_tournament_service.entity.PlayerRating;

public record RatingResponse(
        Long playerId,
        Long gameId,
        Integer elo,
        Integer matchesPlayed,
        Integer wins,
        Integer losses
) {
    public static RatingResponse from(PlayerRating r) {
        return new RatingResponse(r.getPlayerId(), r.getGameId(), r.getElo(),
                r.getMatchesPlayed(), r.getWins(), r.getLosses());
    }
}
