package com.esport.api_gateway.config;

import org.springframework.cloud.gateway.config.HttpClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Wallet, Boutique, Coaching et Stream s'inscrivent sous leur nom d'hôte. Le DNS de Docker annonce une durée de vie de 10 min :
 * un conteneur redémarré avec une nouvelle adresse IP restait injoignable tout ce temps. On la limite à 5 s.
 */
@Configuration
public class HttpClientConfig {

    @Bean
    HttpClientCustomizer shortDnsCache() {
        return client -> client.resolver(dns -> dns.cacheMaxTimeToLive(Duration.ofSeconds(5)));
    }
}
