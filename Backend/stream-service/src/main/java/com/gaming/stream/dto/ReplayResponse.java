package com.gaming.stream.dto;

import com.gaming.stream.enums.Platform;

import java.time.Instant;
import java.util.UUID;

public record ReplayResponse(UUID id, UUID streamId, String title, String replayUrl, Platform platform,
                             String thumbnailUrl, int durationSeconds, Instant createdAt) {
}
