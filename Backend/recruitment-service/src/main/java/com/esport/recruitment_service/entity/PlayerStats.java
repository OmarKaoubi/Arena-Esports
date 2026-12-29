package com.esport.recruitment_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Copie locale (alimentée par l'événement match.finished) des résultats d'un joueur sur un jeu. */
@Entity
@Table(name = "player_stats",
        uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "game_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", nullable = false, length = 64)
    private String playerId;

    @Column(name = "game_id", nullable = false)
    private Long gameId;

    @Builder.Default
    private Integer matchesPlayed = 0;

    @Builder.Default
    private Integer wins = 0;

    @Builder.Default
    private Integer losses = 0;

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}
