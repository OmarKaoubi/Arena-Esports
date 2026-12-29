package com.esport.match_tournament_service.identity;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Pilote Keycloak avec un compte de service (client « esport-admin-service », droits manage-users / view-users),
 * jamais avec le jeton de l'utilisateur connecté.
 */
@Component
public class KeycloakUserDirectory implements UserDirectory {

    private final RestClient rest;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    private String token;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public KeycloakUserDirectory(
            @Value("${app.keycloak.admin.base-url:http://localhost:8180}") String baseUrl,
            @Value("${app.keycloak.admin.realm:esport}") String realm,
            @Value("${app.keycloak.admin.client-id:esport-admin-service}") String clientId,
            @Value("${app.keycloak.admin.client-secret:esport-admin-secret-dev}") String clientSecret) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.rest = RestClient.builder().requestFactory(factory).baseUrl(baseUrl).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    @Override
    public void setEnabled(String userId, boolean enabled) {
        ignoringNotFound(() -> rest.put().uri("/admin/realms/{r}/users/{id}", realm, userId)
                .headers(h -> h.setBearerAuth(token())).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("enabled", enabled)).retrieve().toBodilessEntity());
    }

    @Override
    public void logout(String userId) {
        ignoringNotFound(() -> rest.post().uri("/admin/realms/{r}/users/{id}/logout", realm, userId)
                .headers(h -> h.setBearerAuth(token())).retrieve().toBodilessEntity());
    }

    @Override
    public void delete(String userId) {
        ignoringNotFound(() -> rest.delete().uri("/admin/realms/{r}/users/{id}", realm, userId)
                .headers(h -> h.setBearerAuth(token())).retrieve().toBodilessEntity());
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<String> realmRoles(String userId) {
        try {
            List<Map<String, Object>> roles = rest.get()
                    .uri("/admin/realms/{r}/users/{id}/role-mappings/realm/composite", realm, userId)
                    .headers(h -> h.setBearerAuth(token())).retrieve().body(List.class);
            return roles == null ? Set.of() : roles.stream().map(r -> (String) r.get("name")).collect(Collectors.toSet());
        } catch (HttpClientErrorException.NotFound e) {
            return Set.of();
        } catch (RestClientException e) {
            throw new IdentityProviderException("Identity provider unavailable", e);
        }
    }

    private void ignoringNotFound(Supplier<?> call) {
        try {
            call.get();
        } catch (HttpClientErrorException.NotFound e) {
            // le compte n'existe déjà plus côté Keycloak : rien à faire
        } catch (RestClientException e) {
            throw new IdentityProviderException("Identity provider unavailable", e);
        }
    }

    /** Jeton du compte de service (client_credentials), mis en cache jusqu'à une minute avant son expiration. */
    private synchronized String token() {
        if (token != null && Instant.now().isBefore(tokenExpiresAt)) {
            return token;
        }
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);
            @SuppressWarnings("unchecked")
            Map<String, Object> body = rest.post().uri("/realms/{r}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
            token = (String) body.get("access_token");
            long seconds = ((Number) body.getOrDefault("expires_in", 60)).longValue();
            tokenExpiresAt = Instant.now().plusSeconds(Math.max(seconds - 60, 5));
            return token;
        } catch (RestClientException e) {
            throw new IdentityProviderException("Identity provider unavailable", e);
        }
    }
}
