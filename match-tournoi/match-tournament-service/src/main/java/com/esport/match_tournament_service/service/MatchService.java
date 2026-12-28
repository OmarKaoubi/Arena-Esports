package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.dto.FinishMatchRequest;
import com.esport.match_tournament_service.dto.MatchRequest;
import com.esport.match_tournament_service.dto.MatchResponse;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.entity.Match;
import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.messaging.MatchEventPublisher;
import com.esport.match_tournament_service.messaging.MatchFinishedEvent;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;
    private final RatingService ratingService;
    private final MatchEventPublisher matchEventPublisher;

    @Transactional
    public MatchResponse create(MatchRequest request) {
        if (request.firstPlayerId().equals(request.secondPlayerId())) {
            throw new IllegalArgumentException("A player cannot play against himself");
        }

        Tournament tournament = null;
        if (request.tournamentId() != null) {
            tournament = tournamentRepository.findById(request.tournamentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Tournament " + request.tournamentId() + " not found"));
            if (tournament.getStatus() != TournamentStatus.OPEN
                    && tournament.getStatus() != TournamentStatus.IN_PROGRESS) {
                throw new IllegalStateException("Tournament must be OPEN or IN_PROGRESS");
            }
            if (!tournament.getGameId().equals(request.gameId())) {
                throw new IllegalArgumentException("Match game must be the tournament game");
            }
            checkParticipantLimit(tournament, request);
        }

        Match match = Match.builder()
                .tournament(tournament)
                .gameId(request.gameId())
                .firstPlayerId(request.firstPlayerId())
                .secondPlayerId(request.secondPlayerId())
                .round(request.round())
                .scheduledAt(request.scheduledAt())
                .build();
        return MatchResponse.from(matchRepository.save(match));
    }

    @Transactional(readOnly = true)
    public PageResponse<MatchResponse> findAll(Long tournamentId, MatchStatus status, Pageable pageable) {
        return PageResponse.of(matchRepository.search(tournamentId, status, pageable), MatchResponse::from);
    }

    @Transactional(readOnly = true)
    public MatchResponse findById(Long id) {
        return MatchResponse.from(getMatch(id));
    }

    @Transactional
    public MatchResponse start(Long id) {
        Match match = getMatch(id);
        if (match.getStatus() != MatchStatus.SCHEDULED) {
            throw new IllegalStateException("Only a SCHEDULED match can be started");
        }
        match.setStatus(MatchStatus.LIVE);

        Tournament tournament = match.getTournament();
        if (tournament != null && tournament.getStatus() == TournamentStatus.OPEN) {
            tournament.setStatus(TournamentStatus.IN_PROGRESS);
        }
        return MatchResponse.from(matchRepository.save(match));
    }

    @Transactional
    public MatchResponse finish(Long id, FinishMatchRequest request) {
        Match match = getMatch(id);
        if (match.getStatus() != MatchStatus.LIVE) {
            throw new IllegalStateException("Only a LIVE match can be finished");
        }
        if (request.firstPlayerScore().equals(request.secondPlayerScore())) {
            throw new IllegalArgumentException("A match cannot end in a draw");
        }

        boolean firstWins = request.firstPlayerScore() > request.secondPlayerScore();
        Long winnerId = firstWins ? match.getFirstPlayerId() : match.getSecondPlayerId();
        Long loserId = firstWins ? match.getSecondPlayerId() : match.getFirstPlayerId();

        match.setFirstPlayerScore(request.firstPlayerScore());
        match.setSecondPlayerScore(request.secondPlayerScore());
        match.setWinnerId(winnerId);
        match.setStatus(MatchStatus.FINISHED);
        Match saved = matchRepository.save(match);

        ratingService.updateRatings(match.getGameId(), winnerId, loserId);

        publishMatchFinishedAfterCommit(saved, winnerId, loserId);
        return MatchResponse.from(saved);
    }

    @Transactional
    public MatchResponse cancel(Long id) {
        Match match = getMatch(id);
        if (match.getStatus() == MatchStatus.FINISHED || match.getStatus() == MatchStatus.CANCELLED) {
            throw new IllegalStateException("A FINISHED or CANCELLED match cannot be cancelled");
        }
        match.setStatus(MatchStatus.CANCELLED);
        return MatchResponse.from(matchRepository.save(match));
    }

    private void checkParticipantLimit(Tournament tournament, MatchRequest request) {
        if (tournament.getMaxParticipants() == null) {
            return;
        }
        Set<Long> participants = new HashSet<>(matchRepository.findFirstPlayerIds(tournament.getId()));
        participants.addAll(matchRepository.findSecondPlayerIds(tournament.getId()));
        participants.add(request.firstPlayerId());
        participants.add(request.secondPlayerId());
        if (participants.size() > tournament.getMaxParticipants()) {
            throw new IllegalStateException("Tournament is full (max " + tournament.getMaxParticipants() + " players)");
        }
    }

    private void publishMatchFinishedAfterCommit(Match match, Long winnerId, Long loserId) {
        MatchFinishedEvent event = new MatchFinishedEvent(
                match.getId(),
                match.getTournament() != null ? match.getTournament().getId() : null,
                match.getGameId(),
                match.getFirstPlayerId(),
                match.getSecondPlayerId(),
                match.getFirstPlayerScore(),
                match.getSecondPlayerScore(),
                winnerId,
                loserId,
                Instant.now()
        );

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                matchEventPublisher.publishMatchFinished(event);
            }
        });
    }

    private Match getMatch(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match " + id + " not found"));
    }
}