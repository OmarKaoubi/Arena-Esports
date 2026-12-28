package com.esport.match_tournament_service.admin;

import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.enums.PlayerStatus;

import java.time.Instant;

public record AdminUserResponse(String id, String username, String displayName, String email,
                                PlayerStatus status, Instant createdAt) {
    public static AdminUserResponse from(Player p) {
        return new AdminUserResponse(p.getId(), p.getUsername(), p.getDisplayName(), p.getEmail(), p.getStatus(), p.getCreatedAt());
    }
}
