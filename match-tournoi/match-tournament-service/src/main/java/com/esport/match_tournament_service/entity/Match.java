package com.esport.match_tournament_service.entity;

import com.esport.match_tournament_service.enums.MatchStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id")
    private Tournament tournament;

    @Column(nullable = false)
    private Long gameId;

    @Column(nullable = false)
    private Long firstPlayerId;

    @Column(nullable = false)
    private Long secondPlayerId;

    private Integer firstPlayerScore;

    private Integer secondPlayerScore;

    private Long winnerId;

    private Integer round;

    private LocalDateTime scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private MatchStatus status = MatchStatus.SCHEDULED;
}