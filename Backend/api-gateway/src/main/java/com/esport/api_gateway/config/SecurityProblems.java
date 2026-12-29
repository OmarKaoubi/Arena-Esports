package com.esport.api_gateway.config;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/** 401 (pas connecté) et 403 (pas le droit) de la gateway elle-même. */
class SecurityProblems implements ServerAuthenticationEntryPoint, ServerAccessDeniedHandler {

    static String detail(HttpStatus status) {
        return status == HttpStatus.UNAUTHORIZED
                ? "Connexion requise : jeton absent, expiré ou invalide"
                : "Accès refusé : ton rôle ne permet pas cette action";
    }

    @Override
    public Mono<Void> commence(ServerWebExchange exchange, AuthenticationException e) {
        exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return Problems.write(exchange, HttpStatus.UNAUTHORIZED, detail(HttpStatus.UNAUTHORIZED));
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, AccessDeniedException e) {
        return Problems.write(exchange, HttpStatus.FORBIDDEN, detail(HttpStatus.FORBIDDEN));
    }
}
