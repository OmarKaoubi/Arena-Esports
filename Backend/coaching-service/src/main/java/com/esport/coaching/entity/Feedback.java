package com.esport.coaching.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Avis laissé par un joueur après une séance terminée (COMPLETED).
 * Une seule note par réservation (contrainte unique sur booking_id).
 */
@Entity
@Table(name = "feedbacks",
        uniqueConstraints = @UniqueConstraint(columnNames = "booking_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(nullable = false)
    private String playerId;   // sub Keycloak du joueur

    // ⬇️ NOUVEAU : nom affiché du joueur (claim "preferred_username", ex. "player1")
    @Column(length = 100)
    private String playerName;

    @Column(nullable = false)
    private String coachId;    // sub Keycloak du coach

    @Column(nullable = false)
    private Integer rating;    // 1 à 5

    @Column(length = 1000)
    private String comment;

    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}