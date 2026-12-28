package com.gaming.stream.dto;

import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;

import java.time.Instant;
import java.util.UUID;

public record StreamSummary(
        UUID id, UUID streamerId, String streamerName, String title, String gameCode, String gameName,
        Platform platform, String thumbnailUrl, StreamStatus status, Instant startedAt, Instant endedAt,
        Long durationSeconds, long viewerCount) {
}
