package com.gaming.stream.messaging.event;

import com.gaming.stream.enums.Platform;

import java.time.Instant;
import java.util.UUID;

public record StreamStartedEvent(UUID eventId, String eventType, int version, UUID streamId, UUID streamerId,
                                 String title, GameRef game, Platform platform, Instant startedAt) {
}
