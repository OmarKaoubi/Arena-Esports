package com.esport.match_tournament_service.game;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ArticleRepository extends JpaRepository<Article, Long> {

    @Query("select a from Article a where (:kind is null or a.kind = :kind) and (:gameId is null or a.gameId = :gameId)")
    Page<Article> search(Article.Kind kind, Long gameId, Pageable pageable);

    boolean existsByGameId(Long gameId);
}
