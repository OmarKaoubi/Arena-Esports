package com.gaming.stream.entity;

import com.gaming.stream.enums.Platform;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "replay")
@Getter
@Setter
public class Replay {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stream_id", nullable = false)
    private StreamSession stream;

    @Column(nullable = false)
    private String title;

    /** An external address, or the name of a stored file for native replays. */
    @Column(nullable = false)
    private String replayUrl;

    /** Native replays only: start of the recording, as the media server names it. Prevents importing it twice. */
    private String recordedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    private String thumbnailUrl;

    @Column(nullable = false)
    private int durationSeconds;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
