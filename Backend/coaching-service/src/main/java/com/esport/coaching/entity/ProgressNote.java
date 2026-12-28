package com.esport.coaching.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Fiche de suivi écrite par le COACH après une séance terminée.
 * Privée : visible seulement par le joueur et le coach de la séance.
 * Une seule fiche par réservation (modifiable ensuite par le coach).
 */
@Entity
@Table(name = "progress_notes",
        uniqueConstraints = @UniqueConstraint(columnNames = "booking_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgressNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Column(nullable = false)
    private String playerId;   // sub Keycloak du joueur

    @Column(nullable = false)
    private String coachId;    // sub Keycloak du coach (auteur)

    @Column(length = 1000)
    private String strengths;  // 💪 points forts

    @Column(nullable = false, length = 1000)
    private String toImprove;  // 🎯 à améliorer

    @Column(length = 500)
    private String nextGoal;   // 🏁 prochain objectif

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}