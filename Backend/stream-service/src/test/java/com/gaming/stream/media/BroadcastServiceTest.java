package com.gaming.stream.media;

import com.gaming.stream.dto.BroadcastInfo;
import com.gaming.stream.entity.StreamCredential;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.repository.StreamCredentialRepository;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BroadcastServiceTest {

    @Mock StreamRepository streams;
    @Mock StreamCredentialRepository credentials;
    @Mock ApplicationEventPublisher events;

    private final CurrentUser owner = new CurrentUser(UUID.randomUUID(), "neo", false);
    private final StreamSession stream = MediaTestData.nativeStream(owner.id());
    private final Map<UUID, StreamCredential> stored = new HashMap<>();
    private BroadcastService service;

    @BeforeEach
    void setUp() {
        when(streams.findByIdAndDeletedAtIsNull(stream.getId())).thenReturn(Optional.of(stream));
        when(credentials.findById(any())).thenAnswer(i -> Optional.ofNullable(stored.get(i.<UUID>getArgument(0))));
        when(credentials.save(any())).thenAnswer(i -> {
            StreamCredential c = i.getArgument(0);
            stored.put(c.getStreamId(), c);
            return c;
        });
        service = new BroadcastService(streams, credentials, new MediaPaths(MediaTestData.PROPERTIES),
                MediaTestData.PROPERTIES, events);
    }

    private static String secret(BroadcastInfo info) {
        return info.streamKey().substring(info.streamKey().indexOf("?pass=") + 6);
    }

    @Test
    void issuesALongRandomKeyAndStoresOnlyItsHash() {
        BroadcastInfo first = service.issue(stream);
        BroadcastInfo second = service.issue(stream);
        assertThat(first.streamKey()).startsWith(stream.getId() + "?pass=");
        assertThat(secret(first)).hasSize(43).isNotEqualTo(secret(second)); // 32 bytes in base64url
        assertThat(stored.get(stream.getId()).getKeyHash()).hasSize(64).doesNotContain(secret(second));
        assertThat(first.toString()).doesNotContain(secret(first));
    }

    @Test
    void obsSettingsFollowTheConfiguredHostAndTheRecordingChoice() {
        assertThat(service.issue(stream).serverUrl()).isEqualTo("rtmp://media.test:1935/live");
        assertThat(service.issue(stream).streamPath()).isEqualTo("live/" + stream.getId());
        stream.setRecordingEnabled(true);
        assertThat(service.issue(stream).serverUrl()).isEqualTo("rtmp://media.test:1935/record");
    }

    @Test
    void theKeyIsNotShownAgain() {
        service.issue(stream);
        assertThat(service.get(stream.getId(), owner).streamKey()).isNull();
    }

    @Test
    void onlyTheRightKeyIsValid() {
        String secret = secret(service.issue(stream));
        assertThat(service.isValidKey(stream, secret)).isTrue();
        assertThat(service.isValidKey(stream, secret + "x")).isFalse();
        assertThat(service.isValidKey(stream, "")).isFalse();
        assertThat(service.isValidKey(stream, null)).isFalse();
        assertThat(service.isValidKey(MediaTestData.nativeStream(owner.id()), secret)).isFalse();
    }

    @Test
    void regeneratingInvalidatesTheOldKeyAndDisconnectsItsUser() {
        String old = secret(service.issue(stream));
        String fresh = secret(service.regenerate(stream.getId(), owner));
        assertThat(service.isValidKey(stream, old)).isFalse();
        assertThat(service.isValidKey(stream, fresh)).isTrue();
        verify(events).publishEvent(new KickPublisher(stream.getId(), "live/" + stream.getId()));
    }

    @Test
    void nobodyElseSeesOrChangesTheKeyNotEvenAnAdmin() {
        for (CurrentUser other : new CurrentUser[]{new CurrentUser(UUID.randomUUID(), "smith", false),
                new CurrentUser(UUID.randomUUID(), "root", true)}) {
            assertThatThrownBy(() -> service.get(stream.getId(), other)).satisfies(status(HttpStatus.FORBIDDEN));
            assertThatThrownBy(() -> service.regenerate(stream.getId(), other)).satisfies(status(HttpStatus.FORBIDDEN));
        }
        verify(credentials, never()).save(any());
    }

    @Test
    void refusesExternalAndEndedStreams() {
        stream.setStatus(StreamStatus.ENDED);
        assertThatThrownBy(() -> service.regenerate(stream.getId(), owner)).satisfies(status(HttpStatus.CONFLICT));
        stream.setPlatform(Platform.TWITCH);
        assertThatThrownBy(() -> service.get(stream.getId(), owner)).satisfies(status(HttpStatus.CONFLICT));
    }

    private static java.util.function.Consumer<Throwable> status(HttpStatus expected) {
        return e -> assertThat(((ApiException) e).status()).isEqualTo(expected);
    }
}
