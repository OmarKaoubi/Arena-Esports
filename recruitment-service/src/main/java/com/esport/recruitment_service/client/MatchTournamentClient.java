package com.esport.recruitment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Communication SYNCHRONE (OpenFeign) vers match-tournament-service.
 * Le service est trouvé par son nom Eureka : aucune URL, aucun port écrit en dur.
 */
@FeignClient(name = "match-tournament-service")
public interface MatchTournamentClient {

    @GetMapping("/api/tournaments/{id}")
    TournamentDto getTournament(@PathVariable("id") Long id);

    @GetMapping("/api/ratings/players/{playerId}")
    PlayerRatingDto getPlayerRating(@PathVariable("playerId") Long playerId,
                                    @RequestParam("gameId") Long gameId);
}
