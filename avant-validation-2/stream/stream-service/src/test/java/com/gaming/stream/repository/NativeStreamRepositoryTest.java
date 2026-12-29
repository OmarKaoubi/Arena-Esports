package com.gaming.stream.repository;

import com.gaming.stream.entity.StreamCredential;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.media.MediaTestData;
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

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Checks migration V2 on a real PostgreSQL. Skipped when Docker is not running. */
@DataJpaTest
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class NativeStreamRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired StreamRepository streams;
    @Autowired StreamCredentialRepository credentials;

    private StreamSession fresh() {
        StreamSession s = MediaTestData.nativeStream(UUID.randomUUID());
        s.setId(null);
        return s;
    }

    @Test
    void nativeStreamsAndTheirCredentialsAreStored() {
        StreamSession saved = streams.saveAndFlush(fresh());
        StreamCredential credential = new StreamCredential();
        credential.setStreamId(saved.getId());
        credential.setOwnerId(saved.getStreamerId());
        credential.setKeyHash("a".repeat(64));
        credential.setCreatedAt(Instant.now());
        credentials.saveAndFlush(credential);
        assertThat(streams.findLocked(saved.getId())).isPresent();
        assertThat(credentials.findById(saved.getId())).isPresent();
    }

    @Test
    void anExternalStreamWithoutUrlIsRefusedByTheDatabase() {
        StreamSession s = fresh();
        s.setPlatform(Platform.TWITCH);
        assertThatThrownBy(() -> streams.saveAndFlush(s)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
