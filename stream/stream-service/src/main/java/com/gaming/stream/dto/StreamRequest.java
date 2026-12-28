package com.gaming.stream.dto;

import com.gaming.stream.enums.Platform;
import jakarta.validation.constraints.*;

@ValidStreamSource
public record StreamRequest(
        @NotBlank @Size(min = 3, max = 100) String title,
        @Size(max = 1000) String description,
        @NotBlank @Pattern(regexp = "^[a-z0-9-]{1,50}$", message = "use lowercase letters, digits and dashes") String gameCode,
        @NotBlank @Size(max = 100) String gameName,
        @NotNull Platform platform,
        /* required, except for NATIVE */ @Size(max = 500) String streamUrl,
        /* NATIVE only, fixed at creation */ Boolean recordingEnabled) {
}
