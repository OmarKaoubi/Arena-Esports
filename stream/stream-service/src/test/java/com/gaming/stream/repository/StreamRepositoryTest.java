package com.gaming.stream.repository;

import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses a real PostgreSQL in Docker. Skipped when Docker is not running. */
@DataJpaTest
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class StreamRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired StreamRepository streams;

    private StreamSession live(UUID streamer) {
        StreamSession s = new StreamSession();
        s.setStreamerId(streamer);
        s.setStreamerName("neo");
        s.setTitle("Ranked");
        s.setGameCode("valorant");
        s.setGameName("Valorant");
        s.setPlatform(Platform.TWITCH);
        s.setStreamUrl("https://www.twitch.tv/neo");
        s.setExternalRef("neo");
        s.setStatus(StreamStatus.LIVE);
        return s;
    }

    @Test
    void databaseAllowsOneLiveStreamPerStreamer() {
        UUID streamer = UUID.randomUUID();
        streams.saveAndFlush(live(streamer));

        assertThatThrownBy(() -> streams.saveAndFlush(live(streamer)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
