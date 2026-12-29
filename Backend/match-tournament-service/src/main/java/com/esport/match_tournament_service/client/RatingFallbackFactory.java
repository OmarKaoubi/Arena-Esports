package com.esport.match_tournament_service.client;

import com.esport.match_tournament_service.dto.RatingResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/** rating-service arrêté, trop lent ou en erreur : réponse dégradée (aucune note) au lieu d'une erreur. */
@Component
public class RatingFallbackFactory implements FallbackFactory<RatingFeignClient> {

    private static final Logger log = LoggerFactory.getLogger(RatingFallbackFactory.class);

    @Override
    public RatingFeignClient create(Throwable cause) {
        log.warn("rating-service indisponible : {} — réponse dégradée", cause.toString());
        return new RatingFeignClient() {
            @Override
            public List<RatingResponse> batch(Long gameId, Collection<String> playerIds) {
                return List.of();
            }

            @Override
            public List<RatingResponse> ratingsOf(String playerId) {
                return List.of();
            }
        };
    }
}
