package com.gaming.stream.dto;

import com.gaming.stream.enums.Platform;
import jakarta.validation.constraints.*;

public record ReplayRequest(
        @NotBlank @Size(min = 3, max = 100) String title,
        @NotBlank @Size(max = 500) String replayUrl,
        @NotNull Platform platform,
        @Size(max = 500) String thumbnailUrl,
        @NotNull @Positive Integer durationSeconds) {
}
