package com.esport.coaching.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // active les @PreAuthorize dans les controllers
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API REST sans session : pas besoin de CSRF
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Consultation publique (visiteurs)
                        .requestMatchers(HttpMethod.GET, "/api/coaching/offers/**", "/api/coaching/coaches/**").permitAll()
                        // Santé du service
                        .requestMatchers("/actuator/health").permitAll()
                        // ⬇️ NOUVEAU (étape 12) : documentation Swagger (publique)
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Endpoints admin
                        .requestMatchers("/api/coaching/admin/**").hasRole("ADMIN")
                        // Tout le reste : token obligatoire
                        .anyRequest().authenticated()
                )

                // Vérification des JWT Keycloak + conversion des rôles
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(new KeycloakRoleConverter()))
                );

        return http.build();
    }
}