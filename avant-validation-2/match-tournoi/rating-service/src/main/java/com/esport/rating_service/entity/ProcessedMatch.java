package com.esport.rating_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Un match déjà pris en compte : rend le traitement idempotent (RabbitMQ livre « au moins une fois »). */
@Entity
@Table(name = "processed_matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedMatch {

    @Id
    @Column(name = "match_id")
    private Long matchId;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt = LocalDateTime.now();

    public ProcessedMatch(Long matchId) {
        this.matchId = matchId;
    }
}
