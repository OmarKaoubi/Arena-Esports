package com.gaming.stream.service;

import com.gaming.stream.entity.ChatMessage;
import com.gaming.stream.entity.StreamCredential;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.media.MediaTestData;
import com.gaming.stream.repository.ChatMessageRepository;
import com.gaming.stream.repository.StreamCredentialRepository;
import com.gaming.stream.repository.StreamRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/** Uses a real PostgreSQL in Docker. Skipped when Docker is not running. */
@DataJpaTest
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@Import(AccountDeletionService.class)
@Testcontainers(disabledWithoutDocker = true)
class AccountDeletionServiceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired AccountDeletionService accounts;
    @Autowired StreamRepository streams;
    @Autowired ChatMessageRepository messages;
    @Autowired StreamCredentialRepository credentials;
    @MockitoBean StreamService service;

    private StreamSession stream(UUID streamer, StreamStatus status) {
        StreamSession s = MediaTestData.nativeStream(UUID.randomUUID());
        s.setId(null);
        s.setStreamerId(streamer);
        s.setStreamerName("neo");
        s.setStatus(status);
        StreamSession saved = streams.saveAndFlush(s);
        StreamCredential c = new StreamCredential();
        c.setStreamId(saved.getId());
        c.setOwnerId(streamer);
        c.setKeyHash("a".repeat(64));
        c.setCreatedAt(Instant.now());
        credentials.saveAndFlush(c);
        return saved;
    }

    private ChatMessage message(StreamSession stream, UUID sender) {
        ChatMessage m = new ChatMessage();
        m.setStream(stream);
        m.setSenderId(sender);
        m.setSenderName("neo");
        m.setContent("gg");
        return messages.saveAndFlush(m);
    }

    @Test
    void nameAndKeysDisappearAndTheLiveStreamEndsWithoutTouchingAnyoneElse() {
        UUID gone = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        StreamSession live = stream(gone, StreamStatus.LIVE);
        StreamSession past = stream(gone, StreamStatus.ENDED);
        StreamSession kept = stream(other, StreamStatus.LIVE);
        ChatMessage theirs = message(kept, gone);
        ChatMessage answer = message(past, other);

        accounts.accountDeleted(gone);
        accounts.accountDeleted(gone); // the message may be delivered twice

        verify(service, atLeastOnce()).end(argThat(s -> s.getId().equals(live.getId())), any());
        verify(service, never()).end(argThat(s -> !s.getId().equals(live.getId())), any());
        assertThat(streams.findById(live.getId()).orElseThrow().getStreamerName()).isEqualTo("Joueur supprimé");
        assertThat(streams.findById(past.getId()).orElseThrow().getStreamerName()).isEqualTo("Joueur supprimé");
        assertThat(messages.findById(theirs.getId()).orElseThrow().getSenderName()).isEqualTo("Joueur supprimé");
        assertThat(credentials.existsById(live.getId())).isFalse();

        assertThat(streams.findById(kept.getId()).orElseThrow().getStreamerName()).isEqualTo("neo");
        assertThat(messages.findById(answer.getId()).orElseThrow().getSenderName()).isEqualTo("neo");
        assertThat(credentials.existsById(kept.getId())).isTrue();
    }
}
