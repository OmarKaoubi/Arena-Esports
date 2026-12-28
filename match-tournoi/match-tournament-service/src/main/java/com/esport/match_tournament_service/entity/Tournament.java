package com.esport.match_tournament_service.entity;

import com.esport.match_tournament_service.enums.TournamentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tournaments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tournament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Verrouillage optimiste : sérialise les inscriptions concurrentes (portable MySQL / MariaDB). */
    @Version
    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(nullable = false, columnDefinition = "bigint not null default 0")
    private Long version;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Long gameId;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private Integer maxParticipants;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TournamentStatus status = TournamentStatus.DRAFT;
}