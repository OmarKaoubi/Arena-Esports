package com.esport.recruitment_service.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Même interrupteur que la Gateway de ce projet : esport.security.enabled
 *  - false (défaut) : service ouvert, comme avant (projet lancé seul, la Gateway filtre)
 *  - true (profil platform) : le service valide lui-même le jeton Keycloak. Les règles par rôle sont ici ;
 *    « ses offres », « ses candidatures » sont vérifiées dans les services (voir {@code security.Me}).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @ConditionalOnProperty(name = "esport.security.enabled", havingValue = "true")
    public SecurityFilterChain securedChain(HttpSecurity http) throws Exception {
        String[] recruiters = {"RECRUITER", "ORGANIZER", "ADMIN"};
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()   // garder le vrai code d'erreur
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus",
                                "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        // Visiteur : les offres. L'écosystème interroge d'autres services : il faut être connecté
                        .requestMatchers("/api/openings/*/ecosystem").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/openings/**").permitAll()
                        .requestMatchers("/api/openings/**").hasAnyRole(recruiters)
                        .requestMatchers("/api/applications/*/accept", "/api/applications/*/reject").hasAnyRole(recruiters)
                        // Journal technique : il contient les événements de tous les utilisateurs
                        .requestMatchers("/api/events/**", "/api/recruitment/events/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "esport.security.enabled", havingValue = "false", matchIfMissing = true)
    public SecurityFilterChain openChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    /** Rôles du realm (realm_access.roles) -> ROLE_RECRUITER, ROLE_PLAYER... */
    private JwtAuthenticationConverter keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
                return List.of();
            }
            return roles.stream().map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r)).toList();
        });
        return converter;
    }
}
