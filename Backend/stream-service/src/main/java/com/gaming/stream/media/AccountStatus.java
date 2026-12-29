package com.gaming.stream.media;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Has an administrator blocked or deleted this account? The gateway already refuses such an account, but OBS does not go
 * through the gateway: it talks to the media server, with a key that outlives the login.
 * Without an address (STREAM running alone) nobody is blocked. When the platform does not answer, nobody is either:
 * an outage must not cut every broadcast.
 */
@Component
public class AccountStatus {

    private static final Duration TTL = Duration.ofSeconds(10);
    private static final int MAX_ENTRIES = 10_000;

    private record Entry(boolean blocked, Instant expiresAt) {
    }

    private record Answer(String status) {
    }

    private final RestClient client;
    private final Map<UUID, Entry> cache = new ConcurrentHashMap<>();

    public AccountStatus(@Value("${app.account-status-url:}") String url) {
        if (url.isBlank()) {
            this.client = null;
            return;
        }
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(1)).build());
        factory.setReadTimeout(Duration.ofSeconds(1));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public boolean isBlocked(UUID accountId) {
        if (client == null) {
            return false;
        }
        Entry known = cache.get(accountId);
        if (known != null && Instant.now().isBefore(known.expiresAt())) {
            return known.blocked();
        }
        boolean blocked = ask(accountId);
        if (cache.size() >= MAX_ENTRIES) {
            cache.clear();
        }
        cache.put(accountId, new Entry(blocked, Instant.now().plus(TTL)));
        return blocked;
    }

    private boolean ask(UUID accountId) {
        try {
            Answer answer = client.get().uri("/internal/accounts/{id}/status", accountId).retrieve().body(Answer.class);
            return answer != null && ("BLOCKED".equals(answer.status()) || "DELETED".equals(answer.status()));
        } catch (RestClientException e) {
            return false;
        }
    }
}
