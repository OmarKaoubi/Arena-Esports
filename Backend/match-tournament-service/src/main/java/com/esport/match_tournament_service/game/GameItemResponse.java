package com.esport.match_tournament_service.game;

public record GameItemResponse(Long id, GameItem.Kind kind, String name, String subtitle, String description, String imageUrl) {

    static GameItemResponse from(GameItem i) {
        return new GameItemResponse(i.getId(), i.getKind(), i.getName(), i.getSubtitle(), i.getDescription(), i.getImageUrl());
    }
}
