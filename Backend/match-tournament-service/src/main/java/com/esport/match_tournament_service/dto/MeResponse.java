package com.esport.match_tournament_service.dto;

import java.util.List;

public record MeResponse(String id, String username, String displayName, String bio, List<String> roles) {
}
