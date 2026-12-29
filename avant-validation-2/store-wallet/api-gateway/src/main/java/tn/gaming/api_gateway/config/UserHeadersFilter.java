package tn.gaming.api_gateway.config;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Transmet l'identité de l'utilisateur connecté aux microservices sous forme d'en-têtes :
 * X-User-Name, X-User-Roles et X-Player-Id. Les en-têtes envoyés par le client sont d'abord
 * supprimés pour qu'on ne puisse pas se faire passer pour un autre joueur.
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerWebExchange cleaned = exchange.mutate().request(r -> r.headers(h -> {
            h.remove("X-User-Name");
            h.remove("X-User-Roles");
            h.remove("X-Player-Id");
        })).build();

        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(auth -> {
                    String roles = String.join(",", auth.getAuthorities().stream()
                            .map(a -> a.getAuthority().replace("ROLE_", "")).toList());
                    Object playerId = auth.getToken().getClaims().get("player_id");
                    return cleaned.mutate().request(r -> r.headers(h -> {
                        h.set("X-User-Name", auth.getName());
                        h.set("X-User-Roles", roles);
                        if (playerId != null) h.set("X-Player-Id", playerId.toString());
                    })).build();
                })
                .defaultIfEmpty(cleaned)
                .flatMap(chain::filter);
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
