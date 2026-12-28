package com.gaming.stream.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_message")
@Getter
@Setter
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stream_id", nullable = false)
    private StreamSession stream;

    @Column(nullable = false)
    private UUID senderId;

    @Column(nullable = false)
    private String senderName;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false)
    private Instant sentAt = Instant.now();

    private Instant deletedAt;
    private UUID deletedBy;
}
