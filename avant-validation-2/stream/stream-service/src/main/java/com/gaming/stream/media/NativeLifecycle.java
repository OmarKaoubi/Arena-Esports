package com.gaming.stream.media;

import com.gaming.stream.dto.MediaChanged;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.service.StreamService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Turns what the media server reports into stream states:
 * CREATED -> LIVE when video arrives, LIVE -> ENDED when it has been gone for longer than the grace period.
 * Every method can be called again with the same news without any effect.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class NativeLifecycle {

    private final StreamRepository streams;
    private final StreamService service;
    private final ApplicationEventPublisher events;

    /** Video is arriving. Returns false when it should not be, so that the caller disconnects the publisher. */
    public boolean online(UUID id) {
        StreamSession stream = streams.findLocked(id).orElse(null);
        if (stream == null || !stream.isNative() || stream.getDeletedAt() != null
                || stream.getStatus() == StreamStatus.ENDED) {
            return false;
        }
        if (stream.getStatus() == StreamStatus.CREATED) {
            if (streams.existsByStreamerIdAndStatus(stream.getStreamerId(), StreamStatus.LIVE)) {
                return false;
            }
            stream.setMediaState(MediaState.ONLINE);
            service.goLive(stream);
        } else if (stream.getMediaState() != MediaState.ONLINE) {
            change(stream, MediaState.ONLINE, null);
        }
        return true;
    }

    /** Video stopped. The stream stays live for now: OBS reconnects by itself after a network problem. */
    public void offline(UUID id) {
        StreamSession stream = streams.findLocked(id).orElse(null);
        if (stream != null && stream.getStatus() == StreamStatus.LIVE && stream.getMediaState() == MediaState.ONLINE) {
            change(stream, MediaState.INTERRUPTED, Instant.now());
        }
    }

    /** Ends the stream if its video has been gone since before the given time. It ended when the video did. */
    public void endIfInterruptedBefore(UUID id, Instant limit) {
        StreamSession stream = streams.findLocked(id).orElse(null);
        if (stream != null && stream.getStatus() == StreamStatus.LIVE
                && stream.getMediaState() == MediaState.INTERRUPTED && stream.getInterruptedAt().isBefore(limit)) {
            service.end(stream, stream.getInterruptedAt());
        }
    }

    private void change(StreamSession stream, MediaState state, Instant interruptedAt) {
        stream.setMediaState(state);
        stream.setInterruptedAt(interruptedAt);
        events.publishEvent(new MediaChanged(stream.getId(), stream.getStatus(), state));
    }
}
