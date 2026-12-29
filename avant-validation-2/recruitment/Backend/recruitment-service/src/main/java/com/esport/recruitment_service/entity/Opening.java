package com.esport.recruitment_service.entity;

import com.esport.recruitment_service.enums.OpeningStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "openings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Opening {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long organizationId;

    /** Compte Keycloak ("sub") qui a publié l'offre : lui seul (et l'ADMIN) la gère. Null en mode libre. */
    @Column(name = "recruiter_id", length = 64)
    private String recruiterId;

    @Column(nullable = false)
    private Long gameId;

    /** Tournoi (match-tournament-service) auquel l'offre est rattachée, optionnel. */
    private Long tournamentId;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    private String requiredRole;

    private Integer minElo;

    private String region;

    private LocalDate deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private OpeningStatus status = OpeningStatus.OPEN;

    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
