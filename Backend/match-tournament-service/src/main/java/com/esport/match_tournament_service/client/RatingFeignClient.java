package com.esport.match_tournament_service.client;

import com.esport.match_tournament_service.dto.RatingResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

/** Appels synchrones vers rating-service. L'adresse vient d'Eureka : seul le nom du service est écrit ici. */
@FeignClient(name = "rating-service", fallbackFactory = RatingFallbackFactory.class)
public interface RatingFeignClient {

    @GetMapping("/api/ratings/batch")
    List<RatingResponse> batch(@RequestParam("gameId") Long gameId, @RequestParam("playerIds") Collection<String> playerIds);

    @GetMapping("/api/ratings/players/{playerId}/all")
    List<RatingResponse> ratingsOf(@PathVariable("playerId") String playerId);
}
