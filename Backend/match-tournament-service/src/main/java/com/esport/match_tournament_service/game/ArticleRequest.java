package com.esport.match_tournament_service.game;

import jakarta.validation.constraints.*;

public record ArticleRequest(
        @NotNull Article.Kind kind,
        Long gameId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 300) String summary,
        @NotBlank @Size(max = 6000) String body,
        @NotBlank @Size(max = 80) String sourceName,
        @Size(max = 300) @Pattern(regexp = Links.WEB, message = Links.WEB_MESSAGE) String sourceUrl
) {
}
