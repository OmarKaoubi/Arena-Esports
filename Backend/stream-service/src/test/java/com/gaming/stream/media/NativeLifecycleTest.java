package com.gaming.stream.media;

import com.gaming.stream.dto.MediaChanged;
import com.gaming.stream.dto.StatusChanged;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.RecordingState;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.messaging.publisher.OutboxWriter;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.service.StreamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NativeLifecycleTest {

    @Mock StreamRepository streams;
    @Mock OutboxWriter outbox;
    @Mock ApplicationEventPublisher events;

    private final StreamSession stream = MediaTestData.nativeStream(UUID.randomUUID());
    private final UUID id = stream.getId();
    private NativeLifecycle lifecycle;

    @BeforeEach
    void setUp() {
        when(streams.findLocked(id)).thenReturn(Optional.of(stream));
        // The real StreamService, so that one set of rules is tested
        lifecycle = new NativeLifecycle(streams, new StreamService(streams, null, null, outbox, events, null, null), events);
    }

    @Test
    void arrivingVideoMakesTheStreamLiveOnce() {
        assertThat(lifecycle.online(id)).isTrue();
        assertThat(lifecycle.online(id)).isTrue(); // repeated hook
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.LIVE);
        assertThat(stream.getMediaState()).isEqualTo(MediaState.ONLINE);
        assertThat(stream.getStartedAt()).isNotNull();
        verify(outbox, times(1)).started(stream);
        verify(events, times(1)).publishEvent(new StatusChanged(id, StreamStatus.LIVE));
    }

    @Test
    void aShortDisconnectKeepsTheStreamLive() {
        lifecycle.online(id);
        lifecycle.offline(id);
        Instant dropped = stream.getInterruptedAt();
        lifecycle.offline(id); // a repeated hook must not restart the countdown
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.LIVE);
        assertThat(stream.getMediaState()).isEqualTo(MediaState.INTERRUPTED);
        assertThat(stream.getInterruptedAt()).isEqualTo(dropped);

        lifecycle.online(id);
        assertThat(stream.getMediaState()).isEqualTo(MediaState.ONLINE);
        assertThat(stream.getInterruptedAt()).isNull();
        verify(outbox, times(1)).started(stream);
        verify(outbox, never()).ended(any());
        verify(events, times(2)).publishEvent(any(MediaChanged.class));
    }

    @Test
    void aLongDisconnectEndsTheStreamAtTheMomentTheVideoStopped() {
        MediaTestData.live(stream);
        stream.setRecordingEnabled(true);
        lifecycle.offline(id);
        Instant dropped = Instant.now().minusSeconds(61);
        stream.setInterruptedAt(dropped);

        lifecycle.endIfInterruptedBefore(id, Instant.now().minusSeconds(120));
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.LIVE);
        lifecycle.endIfInterruptedBefore(id, Instant.now().minusSeconds(60));
        lifecycle.endIfInterruptedBefore(id, Instant.now());

        assertThat(stream.getStatus()).isEqualTo(StreamStatus.ENDED);
        assertThat(stream.getEndedAt()).isEqualTo(dropped);
        assertThat(stream.getMediaState()).isEqualTo(MediaState.OFFLINE);
        assertThat(stream.getRecordingState()).isEqualTo(RecordingState.PENDING);
        verify(outbox, times(1)).ended(stream);
    }

    @Test
    void anEndedStreamNeverComesBack() {
        stream.setStatus(StreamStatus.ENDED);
        assertThat(lifecycle.online(id)).isFalse();
        lifecycle.offline(id);
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.ENDED);
        verifyNoInteractions(outbox);
    }

    @Test
    void deletedUnknownAndSecondLiveStreamsAreRefused() {
        assertThat(lifecycle.online(UUID.randomUUID())).isFalse();
        when(streams.existsByStreamerIdAndStatus(stream.getStreamerId(), StreamStatus.LIVE)).thenReturn(true);
        assertThat(lifecycle.online(id)).isFalse();
        stream.setDeletedAt(Instant.now());
        assertThat(lifecycle.online(id)).isFalse();
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.CREATED);
    }
}
