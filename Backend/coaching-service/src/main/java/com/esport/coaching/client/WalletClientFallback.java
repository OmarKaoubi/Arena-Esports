package com.esport.coaching.client;

import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Plan B si wallet-service ne répond pas (circuit breaker). */
@Slf4j
@Component
public class WalletClientFallback implements FallbackFactory<WalletClient> {

    @Override
    public WalletClient create(Throwable cause) {
        return playerId -> {
            // Le wallet a répondu "404" : ce joueur n'a pas de portefeuille → erreur métier (409)
            if (cause instanceof FeignException.NotFound) {
                throw new BusinessException("Aucun portefeuille trouvé pour le joueur n°" + playerId);
            }
            // Sinon : service arrêté, trop lent... → 503
            log.warn("wallet-service indisponible : {}", cause.toString());
            throw new ServiceUnavailableException("Service portefeuille indisponible, réessayez plus tard");
        };
    }
}