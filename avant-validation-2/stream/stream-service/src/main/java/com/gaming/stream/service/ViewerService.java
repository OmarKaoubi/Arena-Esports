package com.gaming.stream.service;

import com.gaming.stream.dto.ViewerCount;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.repository.StreamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Presence is a Redis sorted set per stream: member = user id, score = last heartbeat. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ViewerService {

    static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final StringRedisTemplate redis;
    private final StreamRepository streams;
    private final SimpMessagingTemplate messaging;
    private final Map<UUID, Long> lastSent = new ConcurrentHashMap<>();

    public ViewerCount join(UUID streamId, UUID userId) {
        StreamSession stream = find(streamId);
        if (stream.getStatus() != StreamStatus.LIVE) {
            throw ApiException.conflict("Stream is not live");
        }
        redis.opsForZSet().add(key(streamId), userId.toString(), System.currentTimeMillis());
        redis.expire(key(streamId), Duration.ofMinutes(5));
        return broadcast(streamId);
    }

    public ViewerCount leave(UUID streamId, UUID userId) {
        find(streamId);
        redis.opsForZSet().remove(key(streamId), userId.toString());
        return broadcast(streamId);
    }

    public ViewerCount current(UUID streamId) {
        find(streamId);
        return new ViewerCount(streamId, count(streamId));
    }

    public long count(UUID streamId) {
        try {
            redis.opsForZSet().removeRangeByScore(key(streamId), 0, System.currentTimeMillis() - TIMEOUT.toMillis());
            Long size = redis.opsForZSet().zCard(key(streamId));
            return size == null ? 0 : size;
        } catch (RuntimeException e) {
            log.warn("Viewer count unavailable: {}", e.getMessage());
            return 0;
        }
    }

    public void clear(UUID streamId) {
        redis.delete(key(streamId));
        lastSent.remove(streamId);
    }

    /** Pushes new counts when viewers expire without calling leave. */
    @Scheduled(fixedDelay = 10_000)
    public void refreshLiveCounts() {
        streams.findByStatusAndDeletedAtIsNull(StreamStatus.LIVE).forEach(s -> {
            long count = count(s.getId());
            if (!Long.valueOf(count).equals(lastSent.get(s.getId()))) {
                send(s.getId(), count);
            }
        });
    }

    private ViewerCount broadcast(UUID streamId) {
        return send(streamId, count(streamId));
    }

    private ViewerCount send(UUID streamId, long count) {
        ViewerCount result = new ViewerCount(streamId, count);
        lastSent.put(streamId, count);
        messaging.convertAndSend("/topic/streams/" + streamId + "/viewers", result);
        return result;
    }

    private StreamSession find(UUID id) {
        return streams.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> ApiException.notFound("Stream"));
    }

    private String key(UUID streamId) {
        return "stream:" + streamId + ":viewers";
    }
}
