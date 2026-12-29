package com.esport.match_tournament_service.client;

import com.esport.match_tournament_service.dto.RatingResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Notes ELO vues par ce service ; la panne de rating-service est absorbée par {@link RatingFallbackFactory}. */
@Component
@RequiredArgsConstructor
public class RatingClient {

    public static final int DEFAULT_ELO = 1000;

    private final RatingFeignClient ratings;

    /** ELO des joueurs classés sur ce jeu ; un joueur absent du résultat vaut {@value #DEFAULT_ELO}. */
    public Map<String, Integer> elos(Long gameId, Collection<String> playerIds) {
        return ratings.batch(gameId, playerIds).stream()
                .collect(Collectors.toMap(RatingResponse::playerId, RatingResponse::elo, (a, b) -> a));
    }

    /** Toutes les notes d'un joueur ; liste vide si rating-service est indisponible. */
    public List<RatingResponse> ratingsOf(String playerId) {
        return ratings.ratingsOf(playerId);
    }
}
