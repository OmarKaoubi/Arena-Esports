package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.media.MediaPaths.Kind;
import com.gaming.stream.repository.StreamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keeps the database in step with the media server, in two ways:
 * hooks tell us at once that something happened, and a periodic check repairs whatever a lost, repeated or late
 * hook got wrong. Both ask the media server what is true rather than trusting the message.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MediaSynchronizer {

    private final MediaMtxClient media;
    private final NativeLifecycle lifecycle;
    private final StreamRepository streams;
    private final MediaProperties properties;
    private final AccountStatus accounts;

    private volatile Instant unreachableSince;

    /** A hook: "online" or "offline" for one path. */
    public void onHook(String event, String path) {
        MediaPaths.parse(path).filter(p -> p.kind() != Kind.WEBRTC).ifPresent(p -> {
            boolean online;
            try {
                online = media.isPublishing(path);
            } catch (RestClientException e) {
                online = "online".equals(event);
            }
            if (online) {
                online(p.streamId(), path);
            } else {
                lifecycle.offline(p.streamId());
            }
        });
    }

    @Scheduled(fixedDelay = 3000)
    public void check() {
        Map<UUID, String> publishing = new HashMap<>();
        try {
            for (String path : media.publishing()) {
                MediaPaths.parse(path).filter(p -> p.kind() != Kind.WEBRTC)
                        .ifPresent(p -> publishing.put(p.streamId(), path));
            }
            unreachableSince = null;
        } catch (RestClientException e) {
            if (unreachableSince == null) {
                unreachableSince = Instant.now();
                log.warn("Media server unreachable: {}", e.getMessage());
            }
            // Not knowing is not the same as "nobody is streaming", unless it lasts
            if (unreachableSince.plus(properties.reconnectGrace()).isAfter(Instant.now())) {
                return;
            }
        }
        List<StreamSession> live = streams.findByPlatformAndStatus(Platform.NATIVE, StreamStatus.LIVE);
        Instant limit = Instant.now().minus(properties.reconnectGrace());
        for (StreamSession stream : live) {
            String path = publishing.remove(stream.getId());
            safely(stream.getId(), () -> {
                if (path != null && accounts.isBlocked(stream.getStreamerId())) {
                    // MediaAuthService refuses the reconnection, so the stream ends after the usual grace period
                    log.info("Disconnecting the publisher of {}: this account is blocked or deleted", stream.getId());
                    media.kick(path);
                } else if (path != null) {
                    if (stream.getMediaState() != MediaState.ONLINE) {
                        online(stream.getId(), path);
                    }
                } else if (stream.getMediaState() == MediaState.ONLINE) {
                    lifecycle.offline(stream.getId());
                } else {
                    lifecycle.endIfInterruptedBefore(stream.getId(), limit);
                }
            });
        }
        // Whoever is left publishes to a stream that is not live: either it just started, or it has no right to
        publishing.forEach((id, path) -> safely(id, () -> online(id, path)));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onKick(KickPublisher kick) {
        safely(kick.streamId(), () -> media.kick(kick.path()));
    }

    private void online(UUID id, String path) {
        if (!lifecycle.online(id)) {
            log.info("Disconnecting the publisher of {}: this stream cannot be live", id);
            media.kick(path);
        }
    }

    /** One stream in trouble must not stop the others. The next check tries again. */
    private void safely(UUID id, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.warn("Could not synchronize stream {}: {}", id, e.getMessage());
        }
    }
}
