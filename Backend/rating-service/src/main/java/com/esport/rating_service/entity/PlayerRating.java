package com.esport.rating_service.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "player_ratings",
        uniqueConstraints = @UniqueConstraint(name = "uk_player_game", columnNames = {"player_id", "game_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", nullable = false, length = 64)
    private String playerId;

    @Column(name = "game_id", nullable = false)
    private Long gameId;

    /** Verrouillage optimiste : deux événements simultanés sur le même joueur ne s'écrasent pas. */
    @Version
    @JsonIgnore
    @Column(nullable = false)
    private Long version;

    /** Copie du nom affiché (fourni par l'événement) : ce service ne connaît pas la table des joueurs. */
    @Column(name = "display_name")
    private String displayName;

    @Builder.Default
    private Integer elo = 1000;

    @Builder.Default
    private Integer matchesPlayed = 0;

    @Builder.Default
    private Integer wins = 0;

    @Builder.Default
    private Integer losses = 0;
}
