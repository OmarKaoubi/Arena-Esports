package com.esport.match_tournament_service.game;

import jakarta.validation.constraints.*;

public record GameRequest(
        @NotBlank @Size(max = 80) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "minuscules, chiffres et tirets seulement") String slug,
        @NotBlank @Size(max = 80) String name,
        @NotBlank @Size(max = 80) String publisher,
        @NotBlank @Size(max = 80) String developer,
        @NotNull @Min(1970) @Max(2100) Integer releaseYear,
        @NotBlank @Size(max = 160) String categories,
        @NotBlank @Size(max = 60) String teamFormat,
        @NotBlank @Size(max = 160) String tagline,
        @NotBlank @Size(max = 1000) String description,
        @Size(max = 300) @Pattern(regexp = Links.IMAGE, message = Links.IMAGE_MESSAGE) String logoUrl,
        @Size(max = 300) @Pattern(regexp = Links.IMAGE, message = Links.IMAGE_MESSAGE) String coverUrl,
        @Size(max = 300) @Pattern(regexp = Links.IMAGE, message = Links.IMAGE_MESSAGE) String bannerUrl,
        @Size(max = 300) @Pattern(regexp = Links.IMAGE, message = Links.IMAGE_MESSAGE) String backgroundUrl,
        @NotBlank @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "couleur attendue, ex. #ff4655") String accent,
        @Size(max = 300) @Pattern(regexp = Links.WEB, message = Links.WEB_MESSAGE) String officialUrl,
        @NotNull Boolean active
) {
}
