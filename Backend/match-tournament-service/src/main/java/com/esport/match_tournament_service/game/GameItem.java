package com.esport.match_tournament_service.game;

import jakarta.persistence.*;
import lombok.*;

/** Contenu d'un jeu : personnage, skin, carte, véhicule, mode ou équipe professionnelle. */
@Entity
@Table(name = "game_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameItem {

    public enum Kind { CHARACTER, SKIN, MAP, VEHICLE, MODE, TEAM }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long gameId;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Kind kind;

    private String name;
    private String subtitle;
    private String description;
    private String imageUrl;
}
