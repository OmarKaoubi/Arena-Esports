package com.esport.recruitment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Communication SYNCHRONE (OpenFeign) : ELO d'un joueur, donné par rating-service et trouvé par son nom dans Eureka. */
@FeignClient(name = "${recruitment.rating-service:rating-service}", contextId = "ratingClient")
public interface RatingClient {

    @GetMapping("/api/ratings/players/{playerId}")
    PlayerRatingDto getPlayerRating(@PathVariable("playerId") String playerId,
                                    @RequestParam("gameId") Long gameId);
}
