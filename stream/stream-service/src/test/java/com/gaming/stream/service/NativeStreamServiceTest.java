package com.gaming.stream.service;

import com.gaming.stream.dto.StreamRequest;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.media.BroadcastService;
import com.gaming.stream.media.KickPublisher;
import com.gaming.stream.media.MediaMtxClient;
import com.gaming.stream.media.MediaTestData;
import com.gaming.stream.messaging.publisher.OutboxWriter;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NativeStreamServiceTest {

    @Mock StreamRepository streams;
    @Mock StreamMapper mapper;
    @Mock PlatformUrlService urls;
    @Mock OutboxWriter outbox;
    @Mock ApplicationEventPublisher events;
    @Mock BroadcastService broadcasts;
    @Mock MediaMtxClient media;

    private final CurrentUser owner = new CurrentUser(UUID.randomUUID(), "neo", false);
    private final StreamSession stream = MediaTestData.nativeStream(owner.id());
    private StreamService service;

    @BeforeEach
    void setUp() {
        when(streams.findByIdAndDeletedAtIsNull(stream.getId())).thenReturn(Optional.of(stream));
        when(streams.save(any())).thenAnswer(i -> i.getArgument(0));
        service = new StreamService(streams, mapper, urls, outbox, events, broadcasts, media);
    }

    private static StreamRequest request(Platform platform, String url, Boolean recording) {
        return new StreamRequest("Ranked", null, "valorant", "Valorant", platform, url, recording);
    }

    @Test
    void creatingANativeStreamNeedsNoUrlAndIssuesAKey() {
        service.create(request(Platform.NATIVE, null, true), owner);
        ArgumentCaptor<StreamSession> saved = ArgumentCaptor.forClass(StreamSession.class);
        verify(streams).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(StreamStatus.CREATED);
        assertThat(saved.getValue().getMediaState()).isEqualTo(MediaState.WAITING);
        assertThat(saved.getValue().isRecordingEnabled()).isTrue();
        assertThat(saved.getValue().getStreamUrl()).isNull();
        verify(broadcasts).issue(saved.getValue());
        verifyNoInteractions(urls);
    }

    @Test
    void externalStreamsAreCreatedAsBeforeWithoutAKey() {
        when(urls.streamRef(any(), any())).thenReturn("neo");
        service.create(request(Platform.TWITCH, "https://www.twitch.tv/neo", null), owner);
        ArgumentCaptor<StreamSession> saved = ArgumentCaptor.forClass(StreamSession.class);
        verify(streams).save(saved.capture());
        assertThat(saved.getValue().getStreamUrl()).isEqualTo("https://www.twitch.tv/neo");
        assertThat(saved.getValue().getMediaState()).isNull();
        verifyNoInteractions(broadcasts, media);
    }

    @Test
    void clickingStartIsNotEnoughWithoutVideo() {
        assertThatThrownBy(() -> service.start(stream.getId(), owner)).isInstanceOf(ApiException.class);
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.CREATED);
        verifyNoInteractions(outbox);

        when(media.isPublishing(stream)).thenReturn(true);
        service.start(stream.getId(), owner);
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.LIVE);
        assertThat(stream.getMediaState()).isEqualTo(MediaState.ONLINE);
    }

    @Test
    void stoppingDisconnectsObs() {
        MediaTestData.live(stream);
        service.stop(stream.getId(), owner);
        assertThat(stream.getStatus()).isEqualTo(StreamStatus.ENDED);
        assertThat(stream.getRecordingState()).isNull();
        verify(events).publishEvent(new KickPublisher(stream.getId(), "live/" + stream.getId()));
    }

    @Test
    void theModeAndTheRecordingChoiceAreFixed() {
        UUID id = stream.getId();
        assertThatThrownBy(() -> service.update(id, request(Platform.TWITCH, "https://www.twitch.tv/neo", null), owner))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.update(id, request(Platform.NATIVE, null, true), owner))
                .isInstanceOf(ApiException.class);
        service.update(id, new StreamRequest("New title", null, "valorant", "Valorant", Platform.NATIVE, null, null), owner);
        assertThat(stream.getTitle()).isEqualTo("New title");
    }
}
