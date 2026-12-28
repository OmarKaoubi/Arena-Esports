package com.esport.recruitment_service.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * match-tournament-service exige un JWT sur ses endpoints (GET /api/** : utilisateur connecté).
 * Recruitment recopie donc l'en-tête Authorization de la requête entrante (envoyé par la Gateway)
 * dans chaque appel Feign. Sans requête entrante (ou en mode libre sans jeton), rien n'est ajouté.
 */
@Configuration
public class FeignAuthConfig {

    @Bean
    public RequestInterceptor bearerTokenRelay() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                String authorization = attrs.getRequest().getHeader("Authorization");
                if (authorization != null && !authorization.isBlank()) {
                    template.header("Authorization", authorization);
                }
            }
        };
    }
}
