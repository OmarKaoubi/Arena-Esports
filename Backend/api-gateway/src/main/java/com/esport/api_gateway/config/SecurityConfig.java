package com.esport.api_gateway.config;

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

    @Bean
    SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        // API internes (ex. MediaMTX -> Stream) : jamais accessibles par la gateway, même avec un jeton
                        .pathMatchers("/internal/**", "/*/internal/**").denyAll()
                        .pathMatchers("/actuator/health/**", "/actuator/info", "/fallback/**").permitAll()
                        // VISITEUR (non connecté) : consultation seule des données publiques
                        .pathMatchers(HttpMethod.GET, "/api/tournaments/**", "/api/matches/**", "/api/ratings/**",
                                "/api/stats/**", "/api/players/**").permitAll()
                        // Stream : chaque règle fine (propriétaire, rôle) est vérifiée par le service ; le chat vérifie le jeton à la connexion STOMP
                        .pathMatchers(HttpMethod.GET, "/api/streams/my-streams", "/api/streams/*/broadcast").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/streams/**", "/api/replays/*/video", "/ws").permitAll()
                        // Coaching : offres, créneaux libres et avis ; les rôles COACH / PLAYER / ADMIN sont vérifiés par le service
                        .pathMatchers(HttpMethod.GET, "/api/coaching/offers/**", "/api/coaching/coaches/**").permitAll()
                        // Boutique : catalogue et objets équipés (affichés sur le profil) ; achats et coins sont vérifiés par les services
                        .pathMatchers(HttpMethod.GET, "/api/store/items/**", "/api/inventory/player/*/equipped").permitAll()
                        // Recrutement : les offres ; l'écosystème d'une offre et les candidatures demandent d'être connecté
                        .pathMatchers("/api/openings/*/ecosystem").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/openings/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") List<String> origins) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(origins);
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        cfg.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }
}
