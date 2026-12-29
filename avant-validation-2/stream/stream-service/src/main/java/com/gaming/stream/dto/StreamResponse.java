package com.gaming.stream.dto;

import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;

import java.time.Instant;
import java.util.UUID;

public record StreamResponse(
        UUID id, UUID streamerId, String streamerName, String title, String description,
        String gameCode, String gameName, Platform platform, String streamUrl, String embedUrl,
        String thumbnailUrl, StreamStatus status, Instant startedAt, Instant endedAt,
        Long durationSeconds, long viewerCount,
        /* native streams only */ PlaybackInfo playback) {
}
