package com.esport.match_tournament_service.game;

import jakarta.persistence.*;
import lombok.*;

/** Fiche d'un jeu. Les tournois, matchs et classements ne gardent que son identifiant. */
@Entity
@Table(name = "games")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Game {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom utilisé dans les adresses : /games/valorant */
    private String slug;
    private String name;
    private String publisher;
    private String developer;
    private Integer releaseYear;
    /** Séparées par des virgules. */
    private String categories;
    private String teamFormat;
    private String tagline;
    @Column(length = 1000)
    private String description;
    private String logoUrl;
    private String coverUrl;
    private String bannerUrl;
    private String backgroundUrl;
    /** Couleur du jeu dans l'interface, ex. #ff4655 */
    private String accent;
    private String officialUrl;

    /** Un jeu retiré garde son historique, mais n'accepte plus de tournoi. */
    @Builder.Default
    private boolean active = true;
}
