package com.esport.match_tournament_service.game;

import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class GameService {

    private final GameRepository games;
    private final GameItemRepository items;
    private final ArticleRepository articles;
    private final TournamentRepository tournaments;
    private final MatchRepository matches;

    @Transactional(readOnly = true)
    public List<GameResponse> findAll() {
        Map<Long, Long> counts = new HashMap<>();
        tournaments.countByGame().forEach(row -> counts.put((Long) row[0], (Long) row[1]));
        return games.findAllByOrderById().stream().map(g -> GameResponse.from(g, counts.getOrDefault(g.getId(), 0L))).toList();
    }

    /** Par identifiant (12) ou par nom d'adresse (valorant). */
    @Transactional(readOnly = true)
    public GameResponse findOne(String idOrSlug) {
        Game game = (idOrSlug.matches("\\d{1,18}") ? games.findById(Long.valueOf(idOrSlug)) : games.findBySlug(idOrSlug))
                .orElseThrow(() -> new ResourceNotFoundException("Jeu " + idOrSlug + " introuvable"));
        return response(game);
    }

    public GameResponse create(GameRequest request) {
        refuseSlugOfAnother(request.slug(), null);
        return response(games.save(fill(new Game(), request)));
    }

    public GameResponse update(Long id, GameRequest request) {
        Game game = game(id);
        refuseSlugOfAnother(request.slug(), id);
        return response(games.save(fill(game, request)));
    }

    public void delete(Long id) {
        Game game = game(id);
        if (tournaments.existsByGameId(id) || matches.existsByGameId(id) || articles.existsByGameId(id)) {
            throw new IllegalStateException("Des tournois, matchs ou articles utilisent ce jeu : désactive-le plutôt");
        }
        items.deleteByGameId(id);
        games.delete(game);
    }

    /** Règle des tournois et des matchs : le jeu doit exister et être proposé. */
    @Transactional(readOnly = true)
    public void requirePlayable(Long id) {
        if (!games.findById(id).map(Game::isActive).orElse(false)) {
            throw new IllegalArgumentException("Ce jeu n'est pas proposé sur la plateforme");
        }
    }

    // ------------------------------------------------------- contenu du jeu

    @Transactional(readOnly = true)
    public List<GameItemResponse> itemsOf(Long id) {
        game(id);
        return items.findByGameIdOrderById(id).stream().map(GameItemResponse::from).toList();
    }

    public GameItemResponse addItem(Long id, GameItemRequest request) {
        game(id);
        return GameItemResponse.from(items.saveAndFlush(fill(GameItem.builder().gameId(id).build(), request)));
    }

    public GameItemResponse updateItem(Long id, Long itemId, GameItemRequest request) {
        return GameItemResponse.from(items.saveAndFlush(fill(item(id, itemId), request)));
    }

    public void deleteItem(Long id, Long itemId) {
        items.delete(item(id, itemId));
    }

    // ------------------------------------------------------- utilitaires

    private Game game(Long id) {
        return games.findById(id).orElseThrow(() -> new ResourceNotFoundException("Jeu " + id + " introuvable"));
    }

    private GameItem item(Long gameId, Long itemId) {
        return items.findById(itemId).filter(i -> i.getGameId().equals(gameId))
                .orElseThrow(() -> new ResourceNotFoundException("Élément " + itemId + " introuvable pour ce jeu"));
    }

    private GameResponse response(Game game) {
        return GameResponse.from(game, tournaments.countByGameId(game.getId()));
    }

    private void refuseSlugOfAnother(String slug, Long id) {
        games.findBySlug(slug).filter(g -> !g.getId().equals(id)).ifPresent(g -> {
            throw new IllegalStateException("Le jeu " + g.getName() + " utilise déjà cette adresse");
        });
    }

    private static Game fill(Game g, GameRequest r) {
        g.setSlug(r.slug());
        g.setName(r.name());
        g.setPublisher(r.publisher());
        g.setDeveloper(r.developer());
        g.setReleaseYear(r.releaseYear());
        g.setCategories(r.categories());
        g.setTeamFormat(r.teamFormat());
        g.setTagline(r.tagline());
        g.setDescription(r.description());
        g.setLogoUrl(r.logoUrl());
        g.setCoverUrl(r.coverUrl());
        g.setBannerUrl(r.bannerUrl());
        g.setBackgroundUrl(r.backgroundUrl());
        g.setAccent(r.accent());
        g.setOfficialUrl(r.officialUrl());
        g.setActive(r.active());
        return g;
    }

    private static GameItem fill(GameItem i, GameItemRequest r) {
        i.setKind(r.kind());
        i.setName(r.name());
        i.setSubtitle(r.subtitle());
        i.setDescription(r.description());
        i.setImageUrl(r.imageUrl());
        return i;
    }
}
