package com.esport.coaching.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Copie locale des joueurs membres d'une organisation.
 * Remplie de façon ASYNCHRONE par l'événement "offer.accepted" (recruitment-service de Yasmine).
 */
@Entity
@Table(name = "organization_memberships",
        uniqueConstraints = @UniqueConstraint(columnNames = "player_number"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrganizationMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_number", nullable = false)
    private Long playerNumber;     // = player_id du token Keycloak

    private Long organizationId;
    private Long gameId;
    private Long applicationId;    // candidature acceptée chez recruitment
    private Instant acceptedAt;
    private Instant receivedAt;    // quand coaching a reçu le message
}