package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.client.RatingClient;
import com.esport.match_tournament_service.config.RabbitConfig;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.messaging.PlayerRenamedEvent;
import com.esport.match_tournament_service.outbox.OutboxService;
import com.esport.match_tournament_service.dto.PlayerProfileResponse;
import com.esport.match_tournament_service.dto.PlayerResponse;
import com.esport.match_tournament_service.dto.ProfileUpdateRequest;
import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.repository.PlayerRepository;
import com.esport.match_tournament_service.repository.TournamentRegistrationRepository;
import com.esport.match_tournament_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final RatingClient ratingClient;
    private final OutboxService outboxService;
    private final TournamentRegistrationRepository registrationRepository;

    /** Crée ou met à jour le profil du joueur à partir de son JWT Keycloak. */
    public Player sync(Jwt jwt) {
        String id = jwt.getSubject();
        String username = firstNonBlank(jwt.getClaimAsString("preferred_username"), id);
        String name = firstNonBlank(jwt.getClaimAsString("name"),
                (nullToEmpty(jwt.getClaimAsString("given_name")) + " " + nullToEmpty(jwt.getClaimAsString("family_name"))).trim(),
                username);
        String email = jwt.getClaimAsString("email");

        Player player = playerRepository.findById(id).orElse(null);
        if (player == null) {
            try {
                return playerRepository.save(Player.builder().id(id).username(username).displayName(name).email(email).build());
            } catch (DataIntegrityViolationException e) {      // deux premières requêtes simultanées
                return playerRepository.findById(id).orElseThrow(() -> e);
            }
        }
        // Le nom affiché appartient au joueur (il peut le modifier) : on ne l'écrase plus avec celui de Keycloak.
        if (!username.equals(player.getUsername()) || !java.util.Objects.equals(email, player.getEmail())) {
            player.setUsername(username);
            player.setEmail(email);
            return playerRepository.save(player);
        }
        return player;
    }

    /** Met à jour le profil du joueur connecté (nom affiché et présentation). */
    @Transactional
    public Player updateCurrent(ProfileUpdateRequest request) {
        Player player = ensureCurrent();
        player.setDisplayName(request.displayName().trim());
        String bio = request.bio() == null ? "" : request.bio().trim();
        player.setBio(bio.isEmpty() ? null : bio);
        Player saved = playerRepository.save(player);
        // rating-service recopie le nom affiché dans son classement : on l'informe du changement (outbox)
        outboxService.record(RabbitConfig.PLAYER_RENAMED_KEY, "player-renamed-" + saved.getId() + "-" + System.nanoTime(),
                new PlayerRenamedEvent(saved.getId(), saved.getDisplayName(), java.time.Instant.now()));
        return saved;
    }

    public Player ensureCurrent() {
        return sync(CurrentUser.jwt());
    }

    @Transactional(readOnly = true)
    public PageResponse<PlayerResponse> list(String q, Pageable pageable) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        return PageResponse.of(playerRepository.search(query, pageable), PlayerResponse::from);
    }

    /** Pas de transaction ouverte pendant l'appel HTTP vers rating-service (pas de connexion DB bloquée). */
    public PlayerProfileResponse profile(String id) {
        Player p = playerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur " + id + " introuvable"));
        long joined = registrationRepository.countByPlayerId(id);
        var ratings = ratingClient.ratingsOf(id);       // liste vide si rating-service est indisponible
        return new PlayerProfileResponse(p.getId(), p.getUsername(), p.getDisplayName(), p.getBio(), p.getCreatedAt(), joined, ratings);
    }

    @Transactional(readOnly = true)
    public Map<String, String> names(Collection<String> ids) {
        return playerRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Player::getId, Player::getDisplayName));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }
}
