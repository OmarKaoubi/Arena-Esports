package tn.gaming.api_gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /**
     * Règles d'accès. Toute requête /api/** doit porter un jeton Keycloak valide.
     *  - ADMIN  : gère le catalogue du store et les wallets
     *  - PLAYER : consulte, achète, équipe, rembourse
     */
    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/actuator/health").permitAll()
                        // Catalogue : lecture pour tous les connectés, modification ADMIN
                        .pathMatchers(HttpMethod.POST, "/api/store/**", "/api/store").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/store/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/store/**").hasRole("ADMIN")
                        // Wallets : création, suppression, crédit/débit manuels réservés à l'ADMIN
                        .pathMatchers(HttpMethod.POST, "/api/wallets").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/wallets/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/wallets/**").hasRole("ADMIN")
                        // Inventaire : joueurs et admins
                        .pathMatchers("/api/inventory/**").hasAnyRole("PLAYER", "ADMIN")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    /**
     * Les clés publiques sont lues sur le réseau interne (keycloak:8080),
     * mais l'émetteur (iss) attendu est l'adresse vue par le navigateur (localhost:8180).
     */
    @Bean
    public ReactiveJwtDecoder jwtDecoder(@Value("${keycloak.jwks-uri}") String jwksUri,
                                         @Value("${keycloak.issuer}") String issuer) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwksUri).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    /** Keycloak place les rôles dans realm_access.roles → on les transforme en ROLE_ADMIN / ROLE_PLAYER. */
    private Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakRoles() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setPrincipalClaimName("preferred_username");
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    @SuppressWarnings("unchecked")
    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return ((List<String>) roles).stream()
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
    }
}
