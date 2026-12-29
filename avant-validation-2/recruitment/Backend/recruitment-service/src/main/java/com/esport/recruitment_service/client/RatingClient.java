package com.esport.recruitment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Communication SYNCHRONE (OpenFeign) : Elo d'un joueur. Le classement a son propre microservice dans la plateforme
 * (rating-service) ; par défaut on garde match-tournament-service, comme dans la première version de Tournoi.
 */
@FeignClient(name = "${recruitment.rating-service:match-tournament-service}", contextId = "ratingClient")
public interface RatingClient {

    @GetMapping("/api/ratings/players/{playerId}")
    PlayerRatingDto getPlayerRating(@PathVariable("playerId") String playerId,
                                    @RequestParam("gameId") Long gameId);
}
