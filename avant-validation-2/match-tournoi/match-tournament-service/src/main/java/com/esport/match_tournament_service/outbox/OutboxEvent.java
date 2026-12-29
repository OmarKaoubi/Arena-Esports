package com.esport.match_tournament_service.outbox;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Message à publier, écrit dans la MÊME transaction que le changement métier (pattern « transactional outbox »). */
@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "routing_key", nullable = false)
    private String routingKey;

    @Column(name = "message_id", nullable = false, length = 100)
    private String messageId;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    /** {@code null} tant que le broker n'a pas confirmé la réception. */
    @Column(name = "sent_at")
    private LocalDateTime sentAt;
}
