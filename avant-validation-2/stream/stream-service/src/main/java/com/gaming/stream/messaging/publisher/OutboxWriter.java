package com.gaming.stream.messaging.publisher;

import com.gaming.stream.entity.OutboxEvent;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.messaging.event.GameRef;
import com.gaming.stream.messaging.event.StreamEndedEvent;
import com.gaming.stream.messaging.event.StreamStartedEvent;
import com.gaming.stream.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

/** Saves events in the same transaction as the status change. */
@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private final OutboxEventRepository repository;
    private final JsonMapper json;

    public void started(StreamSession s) {
        UUID id = UUID.randomUUID();
        save(id, s, "StreamStarted", "stream.started", new StreamStartedEvent(id, "StreamStarted", 1, s.getId(),
                s.getStreamerId(), s.getTitle(), game(s), s.getPlatform(), s.getStartedAt()));
    }

    public void ended(StreamSession s) {
        UUID id = UUID.randomUUID();
        save(id, s, "StreamEnded", "stream.ended", new StreamEndedEvent(id, "StreamEnded", 1, s.getId(),
                s.getStreamerId(), s.getTitle(), game(s), s.getStartedAt(), s.getEndedAt(), s.durationSeconds()));
    }

    private GameRef game(StreamSession s) {
        return new GameRef(s.getGameCode(), s.getGameName());
    }

    private void save(UUID id, StreamSession stream, String type, String routingKey, Object payload) {
        OutboxEvent event = new OutboxEvent();
        event.setId(id);
        event.setStream(stream);
        event.setEventType(type);
        event.setRoutingKey(routingKey);
        event.setPayload(json.writeValueAsString(payload));
        repository.save(event);
    }
}
