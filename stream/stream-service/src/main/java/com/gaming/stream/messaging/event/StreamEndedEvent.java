package com.gaming.stream.messaging.event;

import java.time.Instant;
import java.util.UUID;

public record StreamEndedEvent(UUID eventId, String eventType, int version, UUID streamId, UUID streamerId,
                               String title, GameRef game, Instant startedAt, Instant endedAt,
                               long durationSeconds) {
}
