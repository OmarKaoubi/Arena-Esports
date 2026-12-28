package com.esport.match_tournament_service.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "player_ratings",
        uniqueConstraints = @UniqueConstraint(columnNames = {"player_id", "game_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(name = "game_id", nullable = false)
    private Long gameId;

    @Version
    @JsonIgnore
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version;

    @Builder.Default
    private Integer elo = 1000;

    @Builder.Default
    private Integer matchesPlayed = 0;

    @Builder.Default
    private Integer wins = 0;

    @Builder.Default
    private Integer losses = 0;
}