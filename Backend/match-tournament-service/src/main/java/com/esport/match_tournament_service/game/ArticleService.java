package com.esport.match_tournament_service.game;

import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class ArticleService {

    private final ArticleRepository articles;
    private final GameRepository games;

    @Transactional(readOnly = true)
    public PageResponse<ArticleResponse> findAll(Article.Kind kind, Long gameId, Pageable pageable) {
        return PageResponse.of(articles.search(kind, gameId, pageable), ArticleResponse::from);
    }

    @Transactional(readOnly = true)
    public ArticleResponse findById(Long id) {
        return ArticleResponse.from(article(id));
    }

    public ArticleResponse create(ArticleRequest request) {
        Article article = Article.builder().publishedAt(LocalDateTime.now()).build();
        return ArticleResponse.from(articles.save(fill(article, request)));
    }

    public ArticleResponse update(Long id, ArticleRequest request) {
        return ArticleResponse.from(articles.save(fill(article(id), request)));
    }

    public void delete(Long id) {
        articles.delete(article(id));
    }

    private Article article(Long id) {
        return articles.findById(id).orElseThrow(() -> new ResourceNotFoundException("Article " + id + " introuvable"));
    }

    private Article fill(Article a, ArticleRequest r) {
        if (r.gameId() != null && !games.existsById(r.gameId())) {
            throw new IllegalArgumentException("Jeu " + r.gameId() + " inconnu");
        }
        if (r.kind() == Article.Kind.NEWS && r.sourceUrl() == null) {
            throw new IllegalArgumentException("Une actualité doit citer sa source (adresse https)");
        }
        a.setKind(r.kind());
        a.setGameId(r.gameId());
        a.setTitle(r.title());
        a.setSummary(r.summary());
        a.setBody(r.body());
        a.setSourceName(r.sourceName());
        a.setSourceUrl(r.sourceUrl());
        return a;
    }
}
