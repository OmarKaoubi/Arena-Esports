package com.esport.api_gateway;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Sécurité de la Gateway, activable par un interrupteur : esport.security.enabled
 *
 *  - false (défaut) : tout est ouvert, aucun Keycloak ni token nécessaire (tests libres)
 *  - true           : la Gateway est OAuth2 Resource Server et valide le JWT émis par Keycloak
 *                     (signature, expiration) avant de laisser passer la requête, puis contrôle le rôle :
 *                       401 = pas de jeton valide, 403 = jeton valide mais rôle insuffisant
 *
 * Rôles du realm "esport" :
 *  - RECRUITER : organisation, peut tout faire (créer/modifier/supprimer les offres, accepter/refuser)
 *  - PLAYER    : joueur, lecture + candidature (postuler / retirer sa candidature)
 *
 * Le CORS (frontend Angular sur localhost:4200) est géré ici dans les deux modes.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /** Mode sécurisé : JWT Keycloak obligatoire. */
    @Bean
    @ConditionalOnProperty(name = "esport.security.enabled", havingValue = "true")
    public SecurityWebFilterChain securedChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        // Documentation OpenAPI / Swagger UI de chaque microservice, via la Gateway
                        .pathMatchers("/*/v3/api-docs/**", "/*/swagger-ui/**", "/*/swagger-ui.html").permitAll()
                        // Recruitment : lecture pour les deux rôles
                        .pathMatchers(HttpMethod.GET, "/recruitment-service/api/**").hasAnyRole("RECRUITER", "PLAYER")
                        // Recruitment : un joueur peut postuler et retirer sa candidature
                        .pathMatchers(HttpMethod.POST, "/recruitment-service/api/applications").hasAnyRole("RECRUITER", "PLAYER")
                        .pathMatchers(HttpMethod.PUT, "/recruitment-service/api/applications/*/withdraw").hasAnyRole("RECRUITER", "PLAYER")
                        // Recruitment : tout le reste (créer/modifier/fermer/supprimer une offre, accepter/refuser) = RECRUITER
                        .pathMatchers("/recruitment-service/api/**").hasRole("RECRUITER")
                        // Autres microservices : jeton valide suffisant
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRolesConverter())))
                .build();
    }

    /** Mode libre : aucune authentification. */
    @Bean
    @ConditionalOnProperty(name = "esport.security.enabled", havingValue = "false", matchIfMissing = true)
    public SecurityWebFilterChain openChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeExchange(exchange -> exchange.anyExchange().permitAll())
                .build();
    }

    /**
     * Keycloak place les rôles du realm dans le claim "realm_access.roles".
     * On les transforme en autorités Spring "ROLE_<nom>" pour pouvoir utiliser hasRole(...).
     */
    private ReactiveJwtAuthenticationConverter keycloakRolesConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>();
            Object realmAccess = jwt.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
                for (Object role : roles) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            return Flux.fromIterable(authorities);
        });
        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
