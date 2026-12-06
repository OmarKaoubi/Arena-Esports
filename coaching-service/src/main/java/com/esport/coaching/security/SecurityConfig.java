package com.esport.coaching.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity   // active @PreAuthorize("hasRole('COACH')") sur les controllers
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Visiteur : lecture publique des offres et des créneaux
                        .requestMatchers(HttpMethod.GET,
                                "/api/coaching/offers/**",
                                "/api/coaching/coaches/**").permitAll()
                        // Monitoring
                        .requestMatchers("/actuator/health").permitAll()
                        // Admin
                        .requestMatchers("/api/coaching/admin/**").hasRole("ADMIN")
                        // Tout le reste : token obligatoire
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(new KeycloakRoleConverter())))
                .build();
    }
}