package com.esport.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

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

    // Documentation : Swagger UI + descriptions OpenAPI, ouverts sans token
    private static final String[] PUBLIC_DOCS = {
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/webjars/**",
            "/v3/api-docs/**",
            "/docs/**"
    };

    // ⬇️ NOUVEAU (front-end) : origines autorisées à appeler la Gateway depuis un navigateur
    //    (modifiable par variable d'environnement FRONTEND_URL)
    @Value("${FRONTEND_URL:http://localhost:4200}")
    private String frontendUrl;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // ⬇️ NOUVEAU : CORS traité AVANT la sécurité → le "preflight" OPTIONS passe sans jeton
                .cors(Customizer.withDefaults())
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()             // ⬇️ NOUVEAU : preflight CORS
                        .pathMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()     // visiteur : lecture publique
                        .pathMatchers(HttpMethod.GET, PUBLIC_DOCS).permitAll()    // documentation
                        .pathMatchers("/actuator/health").permitAll()
                        .anyExchange().authenticated())                            // tout le reste : token obligatoire
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }

    /** ⬇️ NOUVEAU : règles CORS — seul le front Angular a le droit d'appeler l'API depuis un navigateur. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(frontendUrl));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);   // le navigateur garde la réponse du preflight 1 h

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}