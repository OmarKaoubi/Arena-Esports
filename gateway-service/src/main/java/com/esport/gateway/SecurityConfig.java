package com.esport.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    // URL accessibles SANS token (visiteur) — uniquement en lecture (GET)
    private static final String[] PUBLIC_GET = {
            "/api/coaching/offers/**",
            "/api/coaching/coaches/**",
            // Arij : catalogue du store
            "/api/store/items/**",
            // Yasmine : offres de recrutement
            "/api/openings/**"
    };

    // ⬇️ NOUVEAU (documentation) : Swagger UI + descriptions OpenAPI, ouverts sans token.
    // Ce n'est que la DESCRIPTION des API : pour les tester, il faut cliquer sur "Authorize" et coller un jeton.
    private static final String[] PUBLIC_DOCS = {
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/webjars/**",
            "/v3/api-docs/**",           // swagger-config de la page Swagger
            "/docs/**"                   // descriptions OpenAPI des microservices (routes coaching-docs, ...)
    };

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()    // visiteur : lecture publique
                        .pathMatchers(HttpMethod.GET, PUBLIC_DOCS).permitAll()   // ⬇️ NOUVEAU : documentation
                        .pathMatchers("/actuator/health").permitAll()
                        .anyExchange().authenticated())                           // tout le reste : token obligatoire
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}