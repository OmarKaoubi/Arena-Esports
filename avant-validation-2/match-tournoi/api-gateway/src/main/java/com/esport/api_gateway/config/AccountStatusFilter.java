package com.esport.api_gateway.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Un compte bloqué ou supprimé est refusé par TOUS les microservices, même si son jeton est encore valide (15 min au plus).
 * Le statut vient de match-tournament-service et il est gardé 10 s. Si ce service ne répond pas, la requête passe :
 * une panne ne doit pas déconnecter tout le monde (Keycloak refuse de toute façon les nouvelles connexions du compte).
 */
@Component
public class AccountStatusFilter implements GlobalFilter, Ordered {

    private static final Duration TTL = Duration.ofSeconds(10);
    private static final Duration TIMEOUT = Duration.ofSeconds(1);
    private static final int MAX_ENTRIES = 10_000;
    private static final String ACTIVE = "ACTIVE";

    private record Entry(String status, Instant expiresAt) {
    }

    private final Function<String, Mono<String>> lookup;
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    @Autowired
    public AccountStatusFilter(ReactorLoadBalancerExchangeFilterFunction loadBalancer) {
        WebClient client = WebClient.builder().filter(loadBalancer).baseUrl("http://match-tournament-service").build();
        this.lookup = id -> client.get().uri("/internal/accounts/{id}/status", id).retrieve()
                .bodyToMono(Map.class).map(body -> String.valueOf(body.get("status")));
    }

    /** Pour les tests. */
    AccountStatusFilter(Function<String, Mono<String>> lookup) {
        this.lookup = lookup;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal().map(Principal::getName).flatMap(this::statusOf)
                .defaultIfEmpty(ACTIVE)                       // visiteur
                .flatMap(status -> switch (status) {
                    case "BLOCKED" -> refuse(exchange, "Ton compte a été bloqué par un administrateur");
                    case "DELETED" -> refuse(exchange, "Ce compte a été supprimé");
                    default -> chain.filter(exchange);
                });
    }

    private Mono<String> statusOf(String id) {
        Entry known = cache.get(id);
        if (known != null && Instant.now().isBefore(known.expiresAt())) {
            return Mono.just(known.status());
        }
        return lookup.apply(id).timeout(TIMEOUT).onErrorReturn(ACTIVE).doOnNext(status -> {
            if (cache.size() >= MAX_ENTRIES) {
                cache.clear();
            }
            cache.put(id, new Entry(status, Instant.now().plus(TTL)));
        });
    }

    /** "message" et "detail" : selon les sites, c'est l'un ou l'autre qui est affiché. */
    private static Mono<Void> refuse(ServerWebExchange exchange, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(HttpStatus.FORBIDDEN);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"status\":403,\"error\":\"Forbidden\",\"message\":\"" + message + "\",\"detail\":\"" + message + "\"}";
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
