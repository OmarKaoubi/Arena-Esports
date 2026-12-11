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
            // ⬇️ NOUVEAU (intégration) — Yasmine : offres de recrutement
            "/api/openings/**"
    };

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()   // visiteur : lecture publique
                        .pathMatchers("/actuator/health").permitAll()
                        .anyExchange().authenticated())                          // tout le reste : token obligatoire
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}