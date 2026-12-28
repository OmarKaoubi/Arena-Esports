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
    private final com.esport.match_tournament_service.notification.NotificationRepository notificationRepository;

    // ---------------------------------------------------------------- CRUD

    @Transactional
    public TournamentResponse create(TournamentRequest request) {
        validateDates(request);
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
    public PageResponse<TournamentResponse> findAll(TournamentStatus status, String q, Pageable pageable) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        Page<Tournament> page = tournamentRepository.search(status, query, pageable);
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
            throw new IllegalStateException("Only a DRAFT or OPEN tournament can be updated");
        }
        if (!tournament.getGameId().equals(request.gameId()) && matchRepository.existsByTournamentId(id)) {
            throw new IllegalStateException("Cannot change the game of a tournament that already has matches");
        }
        long registered = registrationRepository.countByTournamentId(id);
        if (request.maxParticipants() != null && request.maxParticipants() < registered) {
            throw new IllegalStateException("maxParticipants cannot be lower than the " + registered + " registered players");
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
            throw new IllegalStateException("Only a DRAFT tournament can be opened");
        }
        tournament.setStatus(TournamentStatus.OPEN);
        return toResponse(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse finish(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() != TournamentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Only an IN_PROGRESS tournament can be finished");
        }
        if (matchRepository.existsByTournamentIdAndStatusIn(id, List.of(MatchStatus.SCHEDULED, MatchStatus.LIVE))) {
            throw new IllegalStateException("All matches must be FINISHED or CANCELLED first");
        }
        tournament.setStatus(TournamentStatus.FINISHED);
        return toResponse(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse cancel(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() == TournamentStatus.FINISHED || tournament.getStatus() == TournamentStatus.CANCELLED) {
            throw new IllegalStateException("A FINISHED or CANCELLED tournament cannot be cancelled");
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
            throw new IllegalStateException("A tournament with finished matches cannot be deleted (ratings already updated): cancel it instead");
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
                .orElseThrow(() -> new ResourceNotFoundException("Tournament " + id + " not found"));
        if (tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Registrations are only possible while the tournament is OPEN");
        }
        if (!playerRepository.existsById(playerId)) {
            throw new ResourceNotFoundException("Player " + playerId + " not found");
        }
        if (registrationRepository.existsByTournamentIdAndPlayerId(id, playerId)) {
            throw new IllegalStateException("Already registered in this tournament");
        }
        if (tournament.getMaxParticipants() != null
                && registrationRepository.countByTournamentId(id) >= tournament.getMaxParticipants()) {
            throw new IllegalStateException("Tournament is full (max " + tournament.getMaxParticipants() + " players)");
        }
        registrationRepository.save(TournamentRegistration.builder().tournament(tournament).playerId(playerId).build());
        return toResponse(tournament);
    }

    private TournamentResponse removeRegistration(Long id, String playerId) {
        Tournament tournament = tournamentRepository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament " + id + " not found"));
        if (tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Registrations can only be changed while the tournament is OPEN");
        }
        if (matchRepository.playerHasMatchInTournament(id, playerId)) {
            throw new IllegalStateException("This player already has matches in the tournament");
        }
        if (registrationRepository.deleteRegistration(id, playerId) == 0) {
            throw new ResourceNotFoundException("Player is not registered in this tournament");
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
                .orElseThrow(() -> new ResourceNotFoundException("Tournament " + id + " not found"));
    }

    private void validateDates(TournamentRequest request) {
        if (request.startDate() != null && request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("endDate must be after startDate");
        }
    }
}
