package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.dto.TournamentRequest;
import com.esport.match_tournament_service.dto.TournamentResponse;
import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;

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
        return TournamentResponse.from(tournamentRepository.save(tournament));
    }

    @Transactional(readOnly = true)
    public PageResponse<TournamentResponse> findAll(TournamentStatus status, String q, Pageable pageable) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        return PageResponse.of(tournamentRepository.search(status, query, pageable), TournamentResponse::from);
    }

    @Transactional(readOnly = true)
    public TournamentResponse findById(Long id) {
        return TournamentResponse.from(getTournament(id));
    }

    @Transactional
    public TournamentResponse update(Long id, TournamentRequest request) {
        validateDates(request);
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() != TournamentStatus.DRAFT && tournament.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Only a DRAFT or OPEN tournament can be updated");
        }
        if (!tournament.getGameId().equals(request.gameId())
                && matchRepository.existsByTournamentIdAndStatusIn(id, List.of(MatchStatus.values()))) {
            throw new IllegalStateException("Cannot change the game of a tournament that already has matches");
        }
        tournament.setName(request.name());
        tournament.setGameId(request.gameId());
        tournament.setStartDate(request.startDate());
        tournament.setEndDate(request.endDate());
        tournament.setMaxParticipants(request.maxParticipants());
        return TournamentResponse.from(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse open(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() != TournamentStatus.DRAFT) {
            throw new IllegalStateException("Only a DRAFT tournament can be opened");
        }
        tournament.setStatus(TournamentStatus.OPEN);
        return TournamentResponse.from(tournamentRepository.save(tournament));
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
        return TournamentResponse.from(tournamentRepository.save(tournament));
    }

    @Transactional
    public TournamentResponse cancel(Long id) {
        Tournament tournament = getTournament(id);
        if (tournament.getStatus() == TournamentStatus.FINISHED || tournament.getStatus() == TournamentStatus.CANCELLED) {
            throw new IllegalStateException("A FINISHED or CANCELLED tournament cannot be cancelled");
        }
        tournament.setStatus(TournamentStatus.CANCELLED);
        matchRepository.findByTournamentId(id).stream()
                .filter(m -> m.getStatus() == MatchStatus.SCHEDULED || m.getStatus() == MatchStatus.LIVE)
                .forEach(m -> m.setStatus(MatchStatus.CANCELLED));
        return TournamentResponse.from(tournamentRepository.save(tournament));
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
