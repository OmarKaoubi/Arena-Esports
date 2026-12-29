package com.esport.rating_service.controller;

import com.esport.rating_service.dto.EloRequest;
import com.esport.rating_service.dto.RatingRequest;
import com.esport.rating_service.dto.RatingResponse;
import com.esport.rating_service.service.RatingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Lecture publique (visiteur compris). Écriture réservée à l'administrateur : l'ELO vient normalement des matchs. */
@RestController
@RequestMapping("/api/ratings")
@RequiredArgsConstructor
public class RatingController {

    private final RatingService ratingService;

    @GetMapping
    public List<RatingResponse> leaderboard(@RequestParam Long gameId,
                                            @RequestParam(defaultValue = "50") int limit) {
        return ratingService.leaderboard(gameId, limit);
    }

    @GetMapping("/players/{playerId}")
    public RatingResponse playerRating(@PathVariable String playerId, @RequestParam Long gameId) {
        return ratingService.getRating(playerId, gameId);
    }

    /** Toutes les notes d'un joueur (un jeu = une ligne). */
    @GetMapping("/players/{playerId}/all")
    public List<RatingResponse> allRatings(@PathVariable String playerId) {
        return ratingService.ratingsOfPlayer(playerId);
    }

    /** Notes de plusieurs joueurs pour un jeu (utilisé par le service de tournois pour le seeding). */
    @GetMapping("/batch")
    public List<RatingResponse> batch(@RequestParam Long gameId, @RequestParam List<String> playerIds) {
        return ratingService.batch(gameId, playerIds);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RatingResponse create(@Valid @RequestBody RatingRequest request) {
        return ratingService.create(request);
    }

    /** Corrige un ELO (litige, triche) ; les victoires et défaites ne changent pas. */
    @PutMapping("/players/{playerId}")
    public RatingResponse correct(@PathVariable String playerId, @RequestParam Long gameId, @Valid @RequestBody EloRequest request) {
        return ratingService.correct(playerId, gameId, request.elo());
    }

    @DeleteMapping("/players/{playerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String playerId, @RequestParam Long gameId) {
        ratingService.delete(playerId, gameId);
    }
}
