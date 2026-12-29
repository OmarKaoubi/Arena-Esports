package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.dto.PlayerResponse;
import com.esport.match_tournament_service.dto.TournamentRequest;
import com.esport.match_tournament_service.dto.TournamentResponse;
import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.entity.TournamentRegistration;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.PlayerRepository;
import com.esport.match_tournament_service.repository.TournamentRegistrationRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import com.esport.match_tournament_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final com.esport.match_tournament_service.game.GameService gameService;
    private final com.esport.match_tournament_service.notification.NotificationRepository notificationRepository;

    // ---------------------------------------------------------------- CRUD

    @Transactional
    public TournamentResponse create(TournamentRequest request) {
        validateDates(request);
        gameService.requirePlayable(request.gameId());
        Tournament tournament = Tournament.builder()
                .name(request.name())
                .gameId(request.gameId())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .maxParticipants(request.maxParticipants())
                .build();
        return toResponse(tournamentRepository.save(tournament));
    }

    @Transactional(readOnly = true)
    public PageResponse<TournamentResponse> findAll(TournamentStatus status, Long gameId, String q, Pageable pageable) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        Page<Tournament> page = tournamentRepository.search(status, gameId, query, pageable);
        List<Long> ids = page.getContent().stream().map(Tournament::getId).toList();

        Map<Long, Long> counts = new HashMap<>();
        Set<Long> mine = new HashSet<>();
        if (!ids.isEmpty()) {
            registrationRepository.countByTournamentIds(ids).forEach(row -> counts.put((Long) row[0], (Long) row[1]));
            String me = CurrentUser.idOrNull();            // visiteur anonyme : aucune inscription
            if (me != null) mine.addAll(registrationRepository.findTournamentIdsRegistered(me, ids));
        }
        return PageResponse.of(page, t -> TournamentResponse.from(t, counts.getOrDefault(t.getId(), 0L), mine.contains(t.getId())));
    }

    @Transactional(readOnly = true)
    public TournamentResponse findById(Long id) {
        return toResponse(getTournament(id));
    }

    @Transactional
    public TournamentResponse update(Long id, TournamentRequest request) {
        validateDates(request);
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() != TournamentStatus.DRAFT && tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Seul un tournoi en brouillon ou ouvert peut être modifié");
        }
        if (!tournament.getGameId().equals(request.gameId()) && matchRepository.existsByTournamentId(id)) {
            throw new IllegalStateException("Impossible de changer le jeu d'un tournoi qui a déjà des matchs");
        }
        if (!tournament.getGameId().equals(request.gameId())) {
            gameService.requirePlayable(request.gameId());
        }
        long registered = registrationRepository.countByTournamentId(id);
        if (request.maxParticipants() != null && request.maxParticipants() < registered) {
            throw new IllegalStateException("Le nombre de places ne peut pas être inférieur aux " + registered + " joueurs inscrits");
        }
        tournament.setName(request.name());
        tournament.setGameId(request.gameId());
        tournament.setStartDate(request.startDate());
        tournament.setEndDate(request.endDate());
        tournament.setMaxParticipants(request.maxParticipants());
        return toResponse(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse open(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() != TournamentStatus.DRAFT) {
            throw new IllegalStateException("Seul un tournoi en brouillon peut être ouvert");
        }
        tournament.setStatus(TournamentStatus.OPEN);
        return toResponse(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse finish(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() != TournamentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Seul un tournoi en cours peut être clôturé");
        }
        if (matchRepository.existsByTournamentIdAndStatusIn(id, List.of(MatchStatus.SCHEDULED, MatchStatus.LIVE))) {
            throw new IllegalStateException("Tous les matchs doivent d'abord être terminés ou annulés");
        }
        tournament.setStatus(TournamentStatus.FINISHED);
        return toResponse(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse cancel(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() == TournamentStatus.FINISHED || tournament.getStatus() == TournamentStatus.CANCELLED) {
            throw new IllegalStateException("Un tournoi terminé ou annulé ne peut plus être annulé");
        }
        tournament.setStatus(TournamentStatus.CANCELLED);
        matchRepository.findByTournamentIdOrderByIdAsc(id).stream()
                .filter(m -> m.getStatus() == MatchStatus.SCHEDULED || m.getStatus() == MatchStatus.LIVE)
                .forEach(m -> m.setStatus(MatchStatus.CANCELLED));
        return toResponse(tournamentRepository.save(tournament));
    }

    /** Réservé à l'administrateur. Un tournoi avec des matchs terminés (ELO déjà calculé) ne peut qu'être annulé. */
    @Transactional
    public void delete(Long id) {
        Tournament tournament = getTournament(id);
        if (matchRepository.existsByTournamentIdAndStatusIn(id, List.of(MatchStatus.FINISHED))) {
            throw new IllegalStateException("Un tournoi dont des matchs sont terminés ne peut pas être supprimé (l'ELO est déjà mis à jour)");
        }
        matchRepository.deleteAll(matchRepository.findByTournamentIdOrderByIdAsc(id));
        registrationRepository.deleteAllForTournament(id);
        notificationRepository.deleteAllForTournament(id);
        tournamentRepository.delete(tournament);
    }

    // ------------------------------------------------------- inscriptions

    /** Le joueur connecté s'inscrit lui-même. */
    @Transactional
    public TournamentResponse register(Long id) {
        if (matchRepository.existsByTournamentId(id)) {      // tirage déjà fait : il serait inscrit sans jamais jouer
            throw new IllegalStateException("Les inscriptions sont closes : les matchs ont déjà été tirés au sort");
        }
        return addRegistration(id, CurrentUser.id());
    }

    /** Un organisateur inscrit un joueur. */
    @Transactional
    public TournamentResponse addParticipant(Long id, String playerId) {
        return addRegistration(id, playerId);
    }

    @Transactional
    public TournamentResponse unregister(Long id) {
        return removeRegistration(id, CurrentUser.id());
    }

    @Transactional
    public TournamentResponse removeParticipant(Long id, String playerId) {
        return removeRegistration(id, playerId);
    }

    @Transactional(readOnly = true)
    public List<PlayerResponse> participants(Long id) {
        getTournament(id);
        List<String> ids = registrationRepository.findByTournamentIdOrderByRegisteredAtAscIdAsc(id).stream()
                .map(TournamentRegistration::getPlayerId).toList();
        Map<String, Player> byId = new HashMap<>();
        playerRepository.findAllById(ids).forEach(p -> byId.put(p.getId(), p));
        return ids.stream().map(byId::get).filter(p -> p != null).map(PlayerResponse::from).toList();
    }

    private TournamentResponse addRegistration(Long id, String playerId) {
        Tournament tournament = tournamentRepository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi " + id + " introuvable"));
        if (tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Les inscriptions ne sont pas ouvertes pour ce tournoi");
        }
        Player player = playerRepository.findById(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur " + playerId + " introuvable"));
        if (player.getStatus() != com.esport.match_tournament_service.enums.PlayerStatus.ACTIVE) {
            throw new IllegalStateException("Ce compte est bloqué ou supprimé : il ne peut pas être inscrit");
        }
        if (registrationRepository.existsByTournamentIdAndPlayerId(id, playerId)) {
            throw new IllegalStateException("Déjà inscrit à ce tournoi");
        }
        if (tournament.getMaxParticipants() != null
                && registrationRepository.countByTournamentId(id) >= tournament.getMaxParticipants()) {
            throw new IllegalStateException("Le tournoi est complet (" + tournament.getMaxParticipants() + " joueurs maximum)");
        }
        registrationRepository.save(TournamentRegistration.builder().tournament(tournament).playerId(playerId).build());
        return toResponse(tournament);
    }

    private TournamentResponse removeRegistration(Long id, String playerId) {
        Tournament tournament = tournamentRepository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi " + id + " introuvable"));
        if (tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Les inscriptions ne peuvent être modifiées que si le tournoi est ouvert");
        }
        if (matchRepository.playerHasMatchInTournament(id, playerId)) {
            throw new IllegalStateException("Ce joueur a déjà des matchs dans le tournoi");
        }
        if (registrationRepository.deleteRegistration(id, playerId) == 0) {
            throw new ResourceNotFoundException("Ce joueur n'est pas inscrit à ce tournoi");
        }
        return toResponse(tournament);
    }

    // ------------------------------------------------------------ helpers

    private TournamentResponse toResponse(Tournament t) {
        String me = CurrentUser.idOrNull();
        return TournamentResponse.from(t,
                registrationRepository.countByTournamentId(t.getId()),
                me != null && registrationRepository.existsByTournamentIdAndPlayerId(t.getId(), me));
    }

    private Tournament getTournament(Long id) {
        return tournamentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi " + id + " introuvable"));
    }

    private void validateDates(TournamentRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("La date de fin doit être après la date de début");
        }
    }
}
