package com.esport.match_tournament_service.notification;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", nullable = false, length = 64)
    private String playerId;

    @Column(name = "tournament_id")
    private Long tournamentId;

    /** Direct concerné (notifications STREAM_STARTED uniquement). */
    @Column(name = "stream_id", length = 36)
    private String streamId;

    /** Réservation concernée (notifications COACHING_* uniquement). */
    @Column(name = "booking_id")
    private Long bookingId;

    /** Candidature concernée (notifications APPLICATION_* uniquement). */
    @Column(name = "application_id")
    private Long applicationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 400)
    private String message;

    @Column(nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant readAt;
}
