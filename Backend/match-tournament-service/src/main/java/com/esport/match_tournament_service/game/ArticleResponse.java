package com.esport.match_tournament_service.game;

import java.time.LocalDateTime;

public record ArticleResponse(Long id, Article.Kind kind, Long gameId, String title, String summary, String body,
                              String sourceName, String sourceUrl, LocalDateTime publishedAt) {

    static ArticleResponse from(Article a) {
        return new ArticleResponse(a.getId(), a.getKind(), a.getGameId(), a.getTitle(), a.getSummary(), a.getBody(),
                a.getSourceName(), a.getSourceUrl(), a.getPublishedAt());
    }
}
