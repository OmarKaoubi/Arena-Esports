package com.gaming.stream.service;

import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.messaging.publisher.OutboxWriter;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StreamServiceTest {

    @Mock StreamRepository streams;
    @Mock StreamMapper mapper;
    @Mock PlatformUrlService urls;
    @Mock OutboxWriter outbox;
    @Mock ApplicationEventPublisher events;
    @InjectMocks StreamService service;

    private final CurrentUser owner = new CurrentUser(UUID.randomUUID(), "neo", false);
    private final StreamSession stream = new StreamSession();
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        stream.setId(id);
        stream.setStreamerId(owner.id());
        when(streams.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(stream));
    }

    @Test
    void startMakesStreamLiveAndRecordsOneEvent() {
        service.start(id, owner);

        assertThat(stream.getStatus()).isEqualTo(StreamStatus.LIVE);
        assertThat(stream.getStartedAt()).isNotNull();
        verify(outbox).started(stream);
    }

    @Test
    void startingTwiceIsRefusedWithoutASecondEvent() {
        service.start(id, owner);

        assertThatThrownBy(() -> service.start(id, owner))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
        verify(outbox, times(1)).started(any());
    }

    @Test
    void anotherPlayerCannotStart() {
        CurrentUser intruder = new CurrentUser(UUID.randomUUID(), "smith", false);

        assertThatThrownBy(() -> service.start(id, intruder))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN));
        verifyNoInteractions(outbox);
    }

    @Test
    void adminCanStartAndStopAnyStream() {
        CurrentUser admin = new CurrentUser(UUID.randomUUID(), "root", true);

        service.start(id, admin);
        service.stop(id, admin);

        assertThat(stream.getStatus()).isEqualTo(StreamStatus.ENDED);
        verify(outbox).ended(stream);
    }
}
