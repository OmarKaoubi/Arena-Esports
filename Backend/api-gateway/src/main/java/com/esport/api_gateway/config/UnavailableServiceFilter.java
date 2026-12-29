package com.esport.api_gateway.config;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/**
 * Service absent du registre Eureka, ou encore connu mais injoignable (il redémarre) : 503 clair au lieu d'une erreur technique.
 * Utile aux routes sans disjoncteur (achats, réservations, vidéos) ; les autres ont leur réponse de repli.
 */
@Component
public class UnavailableServiceFilter implements GlobalFilter, Ordered {

    static final String MESSAGE = "Ce service est momentanément indisponible, réessaie dans quelques secondes";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).onErrorResume(
                e -> e instanceof ConnectException || e instanceof NotFoundException,
                e -> Problems.write(exchange, HttpStatus.SERVICE_UNAVAILABLE, MESSAGE));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
