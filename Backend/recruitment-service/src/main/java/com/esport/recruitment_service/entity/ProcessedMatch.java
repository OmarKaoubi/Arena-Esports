package com.esport.recruitment_service.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Match déjà compté dans les statistiques : match.finished peut être livré deux fois. */
@Entity
@Table(name = "processed_matches")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedMatch {

    @Id
    private Long matchId;
}
