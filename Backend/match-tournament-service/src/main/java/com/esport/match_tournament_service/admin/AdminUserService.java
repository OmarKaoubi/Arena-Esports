package com.esport.match_tournament_service.admin;

import com.esport.match_tournament_service.config.RabbitConfig;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.enums.PlayerStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.identity.UserDirectory;
import com.esport.match_tournament_service.messaging.PlayerDeletedEvent;
import com.esport.match_tournament_service.messaging.PlayerRenamedEvent;
import com.esport.match_tournament_service.outbox.OutboxService;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.PlayerRepository;
import com.esport.match_tournament_service.repository.TournamentRegistrationRepository;
import com.esport.match_tournament_service.security.AccountStatusCache;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Gestion des comptes par un administrateur : bloquer / débloquer / supprimer.
 * Le compte Keycloak est modifié d'abord : si Keycloak refuse ou est injoignable, rien n'est changé côté application.
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private static final Logger log = LoggerFactory.getLogger(AdminUserService.class);
    public static final String DELETED_NAME = "Joueur supprimé";

    private final PlayerRepository playerRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final MatchRepository matchRepository;
    private final UserDirectory userDirectory;
    private final AccountStatusCache statusCache;
    private final OutboxService outboxService;
    private final com.esport.match_tournament_service.avatar.AvatarService avatarService;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> list(String q, PlayerStatus status, Pageable pageable) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        return PageResponse.of(playerRepository.adminSearch(query, status, pageable), AdminUserResponse::from);
    }

    @Transactional
    public AdminUserResponse block(String id, String actorId) {
        Player player = target(id, actorId);
        if (player.getStatus() == PlayerStatus.DELETED) {
            throw new IllegalStateException("Ce compte a été supprimé");
        }
        userDirectory.setEnabled(id, false);
        userDirectory.logout(id);                      // coupe aussi les sessions déjà ouvertes
        player.setStatus(PlayerStatus.BLOCKED);
        playerRepository.save(player);
        statusCache.invalidate(id);
        log.info("Admin {} blocked account {}", actorId, id);
        return AdminUserResponse.from(player);
    }

    @Transactional
    public AdminUserResponse unblock(String id, String actorId) {
        Player player = target(id, actorId);
        if (player.getStatus() != PlayerStatus.BLOCKED) {
            throw new IllegalStateException("Seul un compte bloqué peut être débloqué");
        }
        userDirectory.setEnabled(id, true);
        player.setStatus(PlayerStatus.ACTIVE);
        playerRepository.save(player);
        statusCache.invalidate(id);
        log.info("Admin {} unblocked account {}", actorId, id);
        return AdminUserResponse.from(player);
    }

    /**
     * Supprime le compte Keycloak et anonymise le profil. La ligne reste en base (matchs terminés et classement ELO
     * gardent leur historique, sous le nom « Joueur supprimé »). Refusé si le joueur a des matchs à jouer.
     */
    @Transactional
    public AdminUserResponse delete(String id, String actorId) {
        Player player = target(id, actorId);
        if (player.getStatus() == PlayerStatus.DELETED) {
            throw new IllegalStateException("Ce compte a déjà été supprimé");
        }
        if (matchRepository.playerHasUnfinishedMatch(id)) {
            throw new IllegalStateException(
                    "Ce joueur a encore des matchs planifiés ou en direct : annule-les d'abord (ou bloque le compte)");
        }
        registrationRepository.deleteRegistrationsInTournaments(id, List.of(TournamentStatus.DRAFT, TournamentStatus.OPEN));
        userDirectory.logout(id);
        userDirectory.delete(id);

        player.setStatus(PlayerStatus.DELETED);
        player.setDisplayName(DELETED_NAME);
        player.setUsername("deleted-" + id.substring(0, Math.min(8, id.length())));
        player.setEmail(null);
        player.setBio(null);
        avatarService.clear(player);
        playerRepository.save(player);
        outboxService.record(RabbitConfig.PLAYER_RENAMED_KEY, "player-deleted-" + id + "-" + System.nanoTime(),
                new PlayerRenamedEvent(id, DELETED_NAME, Instant.now()));
        outboxService.record(RabbitConfig.PLAYER_DELETED_KEY, "account-deleted-" + id, new PlayerDeletedEvent(id, Instant.now()));
        statusCache.invalidate(id);
        log.info("Admin {} deleted account {}", actorId, id);
        return AdminUserResponse.from(player);
    }

    /** Garde-fous : jamais soi-même, jamais un autre administrateur. */
    private Player target(String id, String actorId) {
        Player player = playerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur " + id + " introuvable"));
        if (id.equals(actorId)) {
            throw new IllegalStateException("Tu ne peux pas bloquer ou supprimer ton propre compte");
        }
        if (userDirectory.realmRoles(id).contains("ADMIN")) {
            throw new IllegalStateException("Un compte administrateur ne peut pas être bloqué ou supprimé ici");
        }
        return player;
    }
}
