package com.esport.coaching.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Recopie le token JWT de l'utilisateur dans chaque appel Feign.
 * Sans ça, profile-service et payment-service répondraient 401.
 */
@Configuration
public class FeignAuthConfig {

    @Bean
    public RequestInterceptor bearerTokenRelay() {
        return template -> {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken jwtAuth) {
                template.header("Authorization", "Bearer " + jwtAuth.getToken().getTokenValue());
            }
        };
    }
}