package com.esport.match_tournament_service.security;

import com.esport.match_tournament_service.enums.PlayerStatus;
import com.esport.match_tournament_service.repository.PlayerRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** Statut des comptes, mis en cache 15 s : un blocage prend effet sans lire la base à chaque requête. */
@Component
public class AccountStatusCache {

    private static final long TTL_SECONDS = 15;

    private record Entry(PlayerStatus status, Instant expiresAt) {
    }

    private final PlayerRepository playerRepository;
    private final ConcurrentHashMap<String, Entry> cache = new ConcurrentHashMap<>();

    public AccountStatusCache(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    /** Un joueur inconnu (jamais connecté) est considéré actif. */
    public PlayerStatus statusOf(String playerId) {
        Entry e = cache.get(playerId);
        if (e != null && Instant.now().isBefore(e.expiresAt())) {
            return e.status();
        }
        PlayerStatus status = playerRepository.findStatusById(playerId).orElse(PlayerStatus.ACTIVE);
        cache.put(playerId, new Entry(status, Instant.now().plusSeconds(TTL_SECONDS)));
        return status;
    }

    public void invalidate(String playerId) {
        cache.remove(playerId);
    }
}
