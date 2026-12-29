package com.esport.match_tournament_service.game;

import jakarta.validation.constraints.*;

public record GameItemRequest(
        @NotNull GameItem.Kind kind,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 100) String subtitle,
        @Size(max = 400) String description,
        @Size(max = 300) @Pattern(regexp = Links.IMAGE, message = Links.IMAGE_MESSAGE) String imageUrl
) {
}
