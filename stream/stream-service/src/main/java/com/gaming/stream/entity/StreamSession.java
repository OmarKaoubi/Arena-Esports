package com.gaming.stream.entity;

import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Table "stream". The class is not named Stream to avoid clashing with java.util.stream.Stream. */
@Entity
@Table(name = "stream")
@Getter
@Setter
public class StreamSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID streamerId;

    @Column(nullable = false)
    private String streamerName;

    @Column(nullable = false)
    private String title;

    private String description;

    @Column(nullable = false)
    private String gameCode;

    @Column(nullable = false)
    private String gameName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    @Column(nullable = false)
    private String streamUrl;

    @Column(nullable = false)
    private String externalRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StreamStatus status = StreamStatus.CREATED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant startedAt;
    private Instant endedAt;
    private Instant deletedAt;

    @Version
    private Long version;

    public Long durationSeconds() {
        if (startedAt == null) {
            return null;
        }
        Instant end = endedAt != null ? endedAt : Instant.now();
        return Duration.between(startedAt, end).toSeconds();
    }
}
