package com.esport.match_tournament_service.dto;

import com.esport.match_tournament_service.entity.Player;

public record PlayerResponse(String id, String username, String displayName) {
    public static PlayerResponse from(Player p) {
        return new PlayerResponse(p.getId(), p.getUsername(), p.getDisplayName());
    }
}
