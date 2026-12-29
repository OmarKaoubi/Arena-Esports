package com.esport.rating_service.dto;

import com.esport.rating_service.entity.PlayerRating;

public record RatingResponse(
        String playerId,
        String playerName,
        Long gameId,
        Integer elo,
        Integer matchesPlayed,
        Integer wins,
        Integer losses
) {
    public static RatingResponse from(PlayerRating r) {
        return new RatingResponse(r.getPlayerId(),
                r.getDisplayName() != null ? r.getDisplayName() : r.getPlayerId(),
                r.getGameId(), r.getElo(), r.getMatchesPlayed(), r.getWins(), r.getLosses());
    }
}
