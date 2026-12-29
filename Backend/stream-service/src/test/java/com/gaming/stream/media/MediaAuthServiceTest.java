package com.gaming.stream.media;

import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.repository.StreamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MediaAuthServiceTest {

    private static final String KEY = "right-key";

    @Mock StreamRepository streams;
    @Mock BroadcastService broadcasts;
    @Mock AccountStatus accounts;

    private final StreamSession stream = MediaTestData.nativeStream(UUID.randomUUID());
    private final String id = stream.getId().toString();
    private MediaAuthService service;

    @BeforeEach
    void setUp() {
        when(streams.findByIdAndDeletedAtIsNull(stream.getId())).thenReturn(Optional.of(stream));
        when(broadcasts.isValidKey(stream, KEY)).thenReturn(true);
        service = new MediaAuthService(streams, broadcasts, MediaTestData.PROPERTIES, accounts);
    }

    private boolean publish(String path, String key) {
        return service.isAllowed(new MediaAuthRequest("", key, "172.18.0.1", "publish", path, "rtmp"));
    }

    private boolean read(String path, String protocol, String ip) {
        return service.isAllowed(new MediaAuthRequest("", "", ip, "read", path, protocol));
    }

    @Test
    void theRightKeyMayPublishBeforeAndDuringTheStream() {
        assertThat(publish("live/" + id, KEY)).isTrue();
        stream.setStatus(StreamStatus.LIVE); // OBS reconnecting
        assertThat(publish("live/" + id, KEY)).isTrue();
    }

    @Test
    void theKeyOfABlockedAccountIsRefused() {
        when(accounts.isBlocked(stream.getStreamerId())).thenReturn(true);
        assertThat(publish("live/" + id, KEY)).isFalse();
    }

    @Test
    void wrongOrMissingKeysAreRefused() {
        assertThat(publish("live/" + id, "wrong")).isFalse();
        assertThat(publish("live/" + id, "")).isFalse();
        assertThat(publish("live/" + id, null)).isFalse();
    }

    @Test
    void aKeyIsUselessOnAnotherPlayersStream() {
        StreamSession other = MediaTestData.nativeStream(UUID.randomUUID());
        when(streams.findByIdAndDeletedAtIsNull(other.getId())).thenReturn(Optional.of(other));
        assertThat(publish("live/" + other.getId(), KEY)).isFalse();
    }

    @Test
    void endedUnknownAndExternalStreamsCannotBePublished() {
        assertThat(publish("live/" + UUID.randomUUID(), KEY)).isFalse();
        stream.setStatus(StreamStatus.ENDED);
        assertThat(publish("live/" + id, KEY)).isFalse();
        stream.setStatus(StreamStatus.CREATED);
        stream.setPlatform(Platform.TWITCH);
        assertThat(publish("live/" + id, KEY)).isFalse();
    }

    @Test
    void theRecordingChoiceCannotBeBypassed() {
        assertThat(publish("record/" + id, KEY)).isFalse();
        stream.setRecordingEnabled(true);
        assertThat(publish("record/" + id, KEY)).isTrue();
        assertThat(publish("live/" + id, KEY)).isFalse();
    }

    @Test
    void onePlayerCannotBroadcastTwice() {
        when(streams.existsByStreamerIdAndStatusAndIdNot(stream.getStreamerId(), StreamStatus.LIVE, stream.getId()))
                .thenReturn(true);
        assertThat(publish("live/" + id, KEY)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "live", "live/", "live/../record/x", "other/11111111-1111-1111-1111-111111111111",
            "live/11111111-1111-1111-1111-111111111111/x", "live/11111111-1111-1111-1111-111111111111\n"})
    void malformedPathsAreRefused(String path) {
        assertThat(publish(path, KEY)).isFalse();
        assertThat(read(path, "hls", "172.18.0.1")).isFalse();
    }

    @Test
    void anyoneMayWatchALiveStreamAndNothingElse() {
        assertThat(read("webrtc/" + id, "webrtc", "172.18.0.1")).isFalse();
        stream.setStatus(StreamStatus.LIVE);
        assertThat(read("webrtc/" + id, "webrtc", "172.18.0.1")).isTrue();
        assertThat(read("live/" + id, "hls", "172.18.0.1")).isTrue();
        assertThat(read("live/" + id, "rtmp", "172.18.0.1")).isFalse();
        stream.setStatus(StreamStatus.ENDED);
        assertThat(read("live/" + id, "hls", "172.18.0.1")).isFalse();
    }

    @Test
    void onlyTheMediaServerItselfWritesTheWebrtcPath() {
        String path = "webrtc/" + id;
        assertThat(service.isAllowed(new MediaAuthRequest("", "", "127.0.0.1", "publish", path, "rtsp"))).isTrue();
        assertThat(service.isAllowed(new MediaAuthRequest("", KEY, "172.18.0.1", "publish", path, "rtsp"))).isFalse();
        assertThat(service.isAllowed(new MediaAuthRequest("", KEY, "127.0.0.1", "publish", path, "rtmp"))).isFalse();
    }

    @Test
    void theControlApiAndRecordingsNeedTheInternalSecret() {
        for (String action : new String[]{"api", "playback"}) {
            assertThat(service.isAllowed(new MediaAuthRequest("mediamtx", MediaTestData.SECRET, "172.18.0.1", action, "", ""))).isTrue();
            assertThat(service.isAllowed(new MediaAuthRequest("mediamtx", "guess", "127.0.0.1", action, "", ""))).isFalse();
            assertThat(service.isAllowed(new MediaAuthRequest("", "", "127.0.0.1", action, "", ""))).isFalse();
        }
    }

    @Test
    void unknownActionsAreRefusedAndTheKeyStaysOutOfLogs() {
        MediaAuthRequest request = new MediaAuthRequest("mediamtx", MediaTestData.SECRET, "127.0.0.1", "metrics", "", "");
        assertThat(service.isAllowed(request)).isFalse();
        assertThat(request.toString()).doesNotContain(MediaTestData.SECRET);
    }
}
