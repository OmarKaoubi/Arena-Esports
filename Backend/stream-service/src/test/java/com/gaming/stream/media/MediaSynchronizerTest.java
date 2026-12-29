package com.gaming.stream.media;

import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.repository.StreamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MediaSynchronizerTest {

    @Mock MediaMtxClient media;
    @Mock NativeLifecycle lifecycle;
    @Mock StreamRepository streams;
    @Mock AccountStatus accounts;

    private final StreamSession stream = MediaTestData.live(MediaTestData.nativeStream(UUID.randomUUID()));
    private final UUID id = stream.getId();
    private final String path = "live/" + id;
    private MediaSynchronizer synchronizer;

    @BeforeEach
    void setUp() {
        when(lifecycle.online(any())).thenReturn(true);
        when(streams.findByPlatformAndStatus(Platform.NATIVE, StreamStatus.LIVE)).thenReturn(List.of(stream));
        synchronizer = new MediaSynchronizer(media, lifecycle, streams, MediaTestData.PROPERTIES, accounts);
    }

    @Test
    void theBroadcastOfABlockedAccountIsCut() {
        when(media.publishing()).thenReturn(Set.of(path));
        synchronizer.check();
        verify(media, never()).kick(anyString());
        when(accounts.isBlocked(stream.getStreamerId())).thenReturn(true);
        synchronizer.check();
        verify(media).kick(path);
    }

    @Test
    void hooksAreCheckedAgainstTheMediaServer() {
        when(media.isPublishing(path)).thenReturn(true);
        synchronizer.onHook("offline", path); // late: OBS is already back
        verify(lifecycle).online(id);
        verify(lifecycle, never()).offline(any());
    }

    @Test
    void hooksStillWorkWhenTheControlApiDoesNot() {
        when(media.isPublishing(path)).thenThrow(new ResourceAccessException("down"));
        synchronizer.onHook("online", path);
        verify(lifecycle).online(id);
        synchronizer.onHook("offline", path);
        verify(lifecycle).offline(id);
    }

    @Test
    void otherPathsAreIgnored() {
        synchronizer.onHook("online", "webrtc/" + id);
        synchronizer.onHook("online", "nonsense");
        verifyNoInteractions(lifecycle, media);
    }

    @Test
    void aPublisherWithoutALiveStreamIsDisconnected() {
        when(media.isPublishing(path)).thenReturn(true);
        when(lifecycle.online(id)).thenReturn(false);
        synchronizer.onHook("online", path);
        verify(media).kick(path);
    }

    @Test
    void theCheckRepairsLostHooks() {
        when(media.publishing()).thenReturn(Set.of());
        synchronizer.check();
        verify(lifecycle).offline(id); // lost "offline"

        UUID started = UUID.randomUUID();
        when(media.publishing()).thenReturn(Set.of(path, "live/" + started, "webrtc/" + started));
        synchronizer.check();
        verify(lifecycle).online(started); // lost "online"
        verify(lifecycle, never()).online(id); // already right
    }

    @Test
    void theCheckEndsStreamsThatDoNotComeBack() {
        stream.setMediaState(MediaState.INTERRUPTED);
        when(media.publishing()).thenReturn(Set.of());
        synchronizer.check();
        verify(lifecycle).endIfInterruptedBefore(eq(id), any());
    }

    @Test
    void anUnreachableMediaServerDoesNotEndStreamsAtOnce() {
        when(media.publishing()).thenThrow(new ResourceAccessException("down"));
        synchronizer.check();
        synchronizer.check();
        verifyNoInteractions(lifecycle);
        verify(media, never()).kick(anyString());
    }

    @Test
    void oneFailingStreamDoesNotStopTheOthers() {
        StreamSession second = MediaTestData.live(MediaTestData.nativeStream(UUID.randomUUID()));
        when(streams.findByPlatformAndStatus(any(), any())).thenReturn(List.of(stream, second));
        when(media.publishing()).thenReturn(Set.of());
        doThrow(new IllegalStateException("locked")).when(lifecycle).offline(id);
        synchronizer.check();
        verify(lifecycle).offline(second.getId());
    }
}
