package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.dto.RatingResponse;
import com.esport.match_tournament_service.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ratings")
@RequiredArgsConstructor
public class RatingController {

    private final RatingService ratingService;

    @GetMapping
    public List<RatingResponse> leaderboard(@RequestParam Long gameId,
                                            @RequestParam(defaultValue = "50") int limit) {
        return ratingService.leaderboard(gameId, limit).stream().map(RatingResponse::from).toList();
    }

    @GetMapping("/players/{playerId}")
    public RatingResponse playerRating(@PathVariable Long playerId, @RequestParam Long gameId) {
        return RatingResponse.from(ratingService.getRating(playerId, gameId));
    }
}
