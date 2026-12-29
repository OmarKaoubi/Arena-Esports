package com.esport.coaching.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Plan B si recruitment-service ne répond pas.
 * Dégradation gracieuse : on renvoie "aucune candidature" → pas de réduction, mais la réservation continue.
 */
@Slf4j
@Component
public class RecruitmentClientFallback implements FallbackFactory<RecruitmentClient> {

    @Override
    public RecruitmentClient create(Throwable cause) {
        return playerId -> {
            log.warn("recruitment-service indisponible ({}) : réservation sans réduction", cause.toString());
            return List.of();
        };
    }
}