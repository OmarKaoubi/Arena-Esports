package com.esport.match_tournament_service.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Le service est un "resource server" : il valide les JWT émis par Keycloak.
 * VISITOR (anonyme) : lecture seule des tournois, matchs, classement, joueurs et stats ; /api/me exige une connexion.
 * Auto-inscription : tout utilisateur connecté (PLAYER). Gestion : ORGANIZER ou ADMIN. Suppression : ADMIN.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AccountStatusCache accountStatusCache) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/v3/api-docs/**").permitAll()
                        // statut d'un compte, demandé par la gateway (qui bloque elle-même /internal/** de l'extérieur)
                        .requestMatchers(HttpMethod.GET, "/internal/accounts/*/status").permitAll()
                        // gestion des comptes (bloquer / débloquer / supprimer) : administrateur uniquement
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // VISITEUR (non connecté) : consultation seule des données publiques
                        .requestMatchers(HttpMethod.GET, "/api/tournaments/**", "/api/matches/**", "/api/ratings/**",
                                "/api/stats/**", "/api/players/**", "/api/games/**", "/api/articles/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        // tout utilisateur connecté (PLAYER, ORGANIZER, ADMIN) modifie son propre profil
                        .requestMatchers(HttpMethod.PUT, "/api/me").authenticated()
                        // … et choisit / téléverse / réinitialise son propre avatar
                        .requestMatchers("/api/me/avatar").authenticated()
                        // … lit et marque comme lues ses propres notifications
                        .requestMatchers("/api/me/notifications/**").authenticated()
                        // tout utilisateur connecté peut s'inscrire / se désinscrire lui-même
                        .requestMatchers(HttpMethod.POST, "/api/tournaments/*/register").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/tournaments/*/register").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/tournaments/*/participants/*").hasAnyRole("ORGANIZER", "ADMIN")
                        // catalogue des jeux et articles : administrateur uniquement
                        .requestMatchers("/api/games/**", "/api/articles/**").hasRole("ADMIN")
                        // suppression : réservée à l'administrateur
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")
                        .requestMatchers("/api/**").hasAnyRole("ORGANIZER", "ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtConverter())))
                // après l'authentification par jeton : un compte bloqué / supprimé est refusé même avec un jeton valide
                .addFilterAfter(new AccountStatusFilter(accountStatusCache),
                        org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    Converter<Jwt, ? extends AbstractAuthenticationToken> jwtConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return converter;
    }

    /** realm_access.roles (Keycloak) -> ROLE_xxx */
    @SuppressWarnings("unchecked")
    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Object realmAccess = jwt.getClaims().get("realm_access");
        if (!(realmAccess instanceof Map<?, ?> map) || !(map.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return ((List<Object>) roles).stream()
                .<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
    }
}
