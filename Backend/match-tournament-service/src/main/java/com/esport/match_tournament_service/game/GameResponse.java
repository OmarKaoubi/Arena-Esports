package com.esport.match_tournament_service.game;

import java.util.List;

public record GameResponse(
        Long id, String slug, String name, String publisher, String developer, Integer releaseYear, List<String> categories,
        String teamFormat, String tagline, String description, String logoUrl, String coverUrl, String bannerUrl,
        String backgroundUrl, String accent, String officialUrl, boolean active, long tournaments
) {
    static GameResponse from(Game g, long tournaments) {
        return new GameResponse(g.getId(), g.getSlug(), g.getName(), g.getPublisher(), g.getDeveloper(), g.getReleaseYear(),
                List.of(g.getCategories().split("\\s*,\\s*")), g.getTeamFormat(), g.getTagline(), g.getDescription(), g.getLogoUrl(),
                g.getCoverUrl(), g.getBannerUrl(), g.getBackgroundUrl(), g.getAccent(), g.getOfficialUrl(), g.isActive(), tournaments);
    }
}
