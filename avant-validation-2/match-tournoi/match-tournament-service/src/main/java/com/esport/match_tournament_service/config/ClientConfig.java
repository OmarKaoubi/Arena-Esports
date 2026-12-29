package com.esport.match_tournament_service.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequestFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class ClientConfig {

    /**
     * RestClient vers rating-service : http://rating-service est résolu via Eureka (répartition de charge côté client).
     * Volontairement un bean {@code RestClient} et NON un {@code RestClient.Builder} : le client Eureka injecte le
     * Builder du contexte, et un Builder « load balanced » ferait résoudre l'adresse d'Eureka lui-même via Eureka.
     */
    @Bean
    RestClient ratingRestClient(LoadBalancerClient loadBalancerClient,
                                @Value("${app.rating-service.url:http://rating-service}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(2000);
        return RestClient.builder()
                .requestFactory(factory)
                .requestInterceptor(new LoadBalancerInterceptor(loadBalancerClient, new LoadBalancerRequestFactory(loadBalancerClient)))
                .baseUrl(baseUrl)
                .build();
    }

    /** Disjoncteur : s'ouvre si 50 % des 10 derniers appels échouent, reste ouvert 10 s puis re-teste. */
    @Bean
    Customizer<Resilience4JCircuitBreakerFactory> circuitBreakerDefaults() {
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(CircuitBreakerConfig.custom()
                        .slidingWindowSize(10)
                        .minimumNumberOfCalls(4)
                        .failureRateThreshold(50)
                        .waitDurationInOpenState(Duration.ofSeconds(10))
                        .build())
                .timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(3)).build())
                .build());
    }
}
