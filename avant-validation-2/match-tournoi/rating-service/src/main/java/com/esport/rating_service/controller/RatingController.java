package com.esport.rating_service.controller;

import com.esport.rating_service.dto.RatingResponse;
import com.esport.rating_service.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Lecture seule (données publiques : visible aussi par un visiteur non connecté). */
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
}
