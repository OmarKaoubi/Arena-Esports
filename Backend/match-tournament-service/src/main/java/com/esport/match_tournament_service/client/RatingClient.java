package com.esport.match_tournament_service.client;

import com.esport.match_tournament_service.dto.RatingResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Appels synchrones vers rating-service, protégés par un retry, un timeout et un disjoncteur.
 * Si rating-service est indisponible, on dégrade (ELO par défaut / profil sans notes) au lieu de planter.
 */
@Component
public class RatingClient {

    private static final Logger log = LoggerFactory.getLogger(RatingClient.class);
    private static final ParameterizedTypeReference<List<RatingResponse>> LIST = new ParameterizedTypeReference<>() {
    };
    public static final int DEFAULT_ELO = 1000;

    private final RestClient rest;
    private final CircuitBreaker breaker;

    public RatingClient(RestClient ratingRestClient, CircuitBreakerFactory<?, ?> circuitBreakerFactory) {
        this.rest = ratingRestClient;
        this.breaker = circuitBreakerFactory.create("rating-service");
    }

    /** ELO de chaque joueur pour un jeu ; les joueurs sans note (ou en cas de panne) valent {@value #DEFAULT_ELO}. */
    public Map<String, Integer> elos(Long gameId, Collection<String> playerIds) {
        List<RatingResponse> ratings = breaker.run(
                () -> withRetry(() -> rest.get()
                        .uri(u -> u.path("/api/ratings/batch").queryParam("gameId", gameId)
                                .queryParam("playerIds", playerIds.toArray()).build())
                        .retrieve().body(LIST)),
                t -> fallback("elos", t));
        Map<String, Integer> result = new HashMap<>();
        if (ratings != null) ratings.forEach(r -> result.put(r.playerId(), r.elo()));
        return result;
    }

    /** Toutes les notes d'un joueur ; liste vide si rating-service est indisponible. */
    public List<RatingResponse> ratingsOf(String playerId) {
        List<RatingResponse> ratings = breaker.run(
                () -> withRetry(() -> rest.get().uri("/api/ratings/players/{id}/all", playerId).retrieve().body(LIST)),
                t -> fallback("ratingsOf", t));
        return ratings == null ? List.of() : ratings;
    }

    private static <T> T withRetry(Supplier<T> call) {
        try {
            return call.get();
        } catch (RuntimeException first) {          // une seule nouvelle tentative, pour absorber un raté ponctuel
            return call.get();
        }
    }

    private static List<RatingResponse> fallback(String operation, Throwable t) {
        log.warn("rating-service indisponible ({}): {} — réponse dégradée", operation, t.toString());
        return null;
    }
}
