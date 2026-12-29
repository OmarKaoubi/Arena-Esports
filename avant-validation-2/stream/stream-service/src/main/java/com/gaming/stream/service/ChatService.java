package com.gaming.stream.service;

import com.gaming.stream.dto.ChatDeleted;
import com.gaming.stream.dto.ChatMessageResponse;
import com.gaming.stream.dto.ChatPage;
import com.gaming.stream.entity.ChatMessage;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.repository.ChatMessageRepository;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository messages;
    private final StreamRepository streams;
    private final StringRedisTemplate redis;

    public ChatMessageResponse save(UUID streamId, String content, CurrentUser user) {
        String text = content == null ? "" : content.strip();
        if (text.isEmpty() || text.length() > 500) {
            throw ApiException.badRequest("A message needs 1 to 500 characters");
        }
        StreamSession stream = find(streamId);
        if (stream.getStatus() != StreamStatus.LIVE) {
            throw ApiException.conflict("Chat is closed because the stream is not live");
        }
        checkSpam(user.id(), text);

        ChatMessage message = new ChatMessage();
        message.setStream(stream);
        message.setSenderId(user.id());
        message.setSenderName(user.name());
        message.setContent(text);
        return toResponse(messages.save(message));
    }

    @Transactional(readOnly = true)
    public ChatPage history(UUID streamId, Long before, int size) {
        if (size < 1 || size > 100) {
            throw ApiException.badRequest("size must be between 1 and 100");
        }
        find(streamId);
        List<ChatMessage> found = messages.findByStreamIdAndDeletedAtIsNullAndIdLessThanOrderByIdDesc(
                streamId, before == null ? Long.MAX_VALUE : before, Limit.of(size + 1));
        boolean more = found.size() > size;
        List<ChatMessageResponse> items = new ArrayList<>(found.stream().limit(size).map(this::toResponse).toList());
        Collections.reverse(items); // oldest first for display
        return new ChatPage(items, more ? items.get(0).id() : null);
    }

    /** Hides a message and returns the stream it belonged to. */
    public UUID delete(Long messageId, UUID adminId) {
        ChatMessage message = messages.findById(messageId).orElseThrow(() -> ApiException.notFound("Message"));
        if (message.getDeletedAt() == null) {
            message.setDeletedAt(Instant.now());
            message.setDeletedBy(adminId);
        }
        return message.getStream().getId();
    }

    public ChatDeleted deletedNotice(Long id) {
        return new ChatDeleted(id, true);
    }

    private void checkSpam(UUID userId, String text) {
        String rateKey = "chat:rate:" + userId;
        redis.opsForValue().setIfAbsent(rateKey, "0", Duration.ofSeconds(10));
        Long sent = redis.opsForValue().increment(rateKey);
        if (sent != null && sent > 5) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Slow down: 5 messages per 10 seconds");
        }
        String previous = redis.opsForValue().getAndSet("chat:last:" + userId, text);
        redis.expire("chat:last:" + userId, Duration.ofMinutes(5));
        if (text.equals(previous)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "You already sent that message");
        }
    }

    private StreamSession find(UUID id) {
        return streams.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> ApiException.notFound("Stream"));
    }

    private ChatMessageResponse toResponse(ChatMessage m) {
        return new ChatMessageResponse(m.getId(), m.getSenderName(), m.getContent(), m.getSentAt());
    }
}
