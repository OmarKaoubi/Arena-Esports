package com.esport.match_tournament_service.game;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Actualité (avec sa source) ou guide. gameId est vide pour un sujet général. */
@Entity
@Table(name = "articles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Article {

    public enum Kind { NEWS, GUIDE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Kind kind;

    private Long gameId;
    private String title;
    private String summary;
    @Column(length = 6000)
    private String body;
    private String sourceName;
    private String sourceUrl;
    private LocalDateTime publishedAt;
}
