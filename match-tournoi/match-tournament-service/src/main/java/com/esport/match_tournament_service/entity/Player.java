package com.esport.match_tournament_service.entity;

import com.esport.match_tournament_service.enums.PlayerStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Profil d'un joueur : l'identifiant est celui du compte Keycloak (claim "sub"). */
@Entity
@Table(name = "players")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Player {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String displayName;

    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    @Builder.Default
    private PlayerStatus status = PlayerStatus.ACTIVE;

    /** Courte présentation, modifiable par le joueur. */
    @Column(length = 500)
    private String bio;

    /** null = avatar par défaut ; "av-NN" = galerie ; "custom:<horodatage>" = image téléversée. */
    @Column(length = 40)
    private String avatar;

    @Column(nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
