package com.esport.api_gateway.config;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/**
 * Service encore connu du registre mais injoignable (il redémarre) : 503 « réessaie dans quelques secondes » au lieu de 500.
 * Utile aux routes sans disjoncteur (achats, réservations, vidéos) ; les autres ont leur réponse de repli.
 */
@Component
public class UnavailableServiceFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).onErrorMap(ConnectException.class,
                e -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable", e));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
