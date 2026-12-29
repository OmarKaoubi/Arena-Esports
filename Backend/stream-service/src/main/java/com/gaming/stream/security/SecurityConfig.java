package com.gaming.stream.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, JwtAuthConverter converter) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                // Order matters: my-streams must come before the public GET /api/streams/*
                .requestMatchers(HttpMethod.GET, "/api/streams/my-streams", "/api/streams/*/broadcast").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/streams", "/api/streams/*", "/api/streams/*/viewers/count",
                        "/api/streams/*/messages", "/api/streams/*/replays", "/api/replays/*/video").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/streams/*/viewers/join",
                        "/api/streams/*/viewers/leave").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/streams", "/api/streams/*/start",
                        "/api/streams/*/stop", "/api/streams/*/replays",
                        "/api/streams/*/broadcast/key").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/streams/*", "/api/replays/*").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/replays/*").hasAnyRole("PLAYER", "ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // The WebSocket token is checked on the STOMP CONNECT frame
                .requestMatchers("/ws", "/actuator/health/**", "/actuator/info", "/error", "/v3/api-docs/**").permitAll()
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)));
        return http.build();
    }
}
