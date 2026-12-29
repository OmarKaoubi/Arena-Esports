package com.esport.coaching.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Copie locale des joueurs membres d'une organisation.
 * Remplie de façon ASYNCHRONE par l'événement "offer.accepted" (recruitment-service de Yasmine).
 */
@Entity
@Table(name = "organization_members",
        uniqueConstraints = @UniqueConstraint(columnNames = "player_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrganizationMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", nullable = false, length = 64)
    private String playerId;       // identifiant du joueur chez recruitment (sub Keycloak, ou ancien numéro)

    private Long organizationId;
    private Long gameId;
    private Long applicationId;    // candidature acceptée chez recruitment
    private Instant acceptedAt;
    private Instant receivedAt;    // quand coaching a reçu le message
}