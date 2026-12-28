package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.dto.FinishMatchRequest;
import com.esport.match_tournament_service.dto.MatchRequest;
import com.esport.match_tournament_service.dto.MatchResponse;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.entity.Match;
import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.config.RabbitConfig;
import com.esport.match_tournament_service.outbox.OutboxService;
import com.esport.match_tournament_service.messaging.MatchFinishedEvent;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.PlayerRepository;
import com.esport.match_tournament_service.repository.TournamentRegistrationRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final OutboxService outboxService;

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
            for (String playerId : List.of(request.firstPlayerId(), request.secondPlayerId())) {
                if (!registrationRepository.existsByTournamentIdAndPlayerId(tournament.getId(), playerId)) {
                    throw new IllegalStateException(playerName(playerId) + " is not registered in this tournament");
                }
            }
        } else {
            for (String playerId : List.of(request.firstPlayerId(), request.secondPlayerId())) {
                if (!playerRepository.existsById(playerId)) {
                    throw new ResourceNotFoundException("Player " + playerId + " not found");
                }
            }
        }

        Match match = Match.builder()
                .tournament(tournament)
                .gameId(request.gameId())
                .firstPlayerId(request.firstPlayerId())
                .secondPlayerId(request.secondPlayerId())
                .round(request.round())
                .scheduledAt(request.scheduledAt())
                .build();
        return toResponse(matchRepository.save(match));
    }

    @Transactional(readOnly = true)
    public PageResponse<MatchResponse> findAll(Long tournamentId, MatchStatus status, String playerId, Pageable pageable) {
        Page<Match> page = matchRepository.search(tournamentId, status, playerId, pageable);
        Map<String, String> names = names(page.getContent());
        return PageResponse.of(page, m -> MatchResponse.from(m, names));
    }

    @Transactional(readOnly = true)
    public MatchResponse findById(Long id) {
        return toResponse(getMatch(id));
    }

    /** Réservé à l'administrateur : seulement un match non terminé (l'ELO ne se « dé-joue » pas). */
    @Transactional
    public void delete(Long id) {
        Match match = getMatch(id);
        if (match.getStatus() == MatchStatus.FINISHED) {
            throw new IllegalStateException("A FINISHED match cannot be deleted (ratings already updated)");
        }
        matchRepository.delete(match);
    }

    public MatchResponse toResponse(Match m) {
        return MatchResponse.from(m, names(List.of(m)));
    }

    public List<MatchResponse> toResponses(List<Match> matches) {
        Map<String, String> names = names(matches);
        return matches.stream().map(m -> MatchResponse.from(m, names)).toList();
    }

    private Map<String, String> names(Collection<Match> matches) {
        Set<String> ids = new HashSet<>();
        matches.forEach(m -> { ids.add(m.getFirstPlayerId()); ids.add(m.getSecondPlayerId()); });
        return playerRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Player::getId, Player::getDisplayName));
    }

    private String playerName(String id) {
        return playerRepository.findById(id).map(Player::getDisplayName).orElse("Player " + id);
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
        return toResponse(matchRepository.save(match));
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
        String winnerId = firstWins ? match.getFirstPlayerId() : match.getSecondPlayerId();
        String loserId = firstWins ? match.getSecondPlayerId() : match.getFirstPlayerId();

        match.setFirstPlayerScore(request.firstPlayerScore());
        match.setSecondPlayerScore(request.secondPlayerScore());
        match.setWinnerId(winnerId);
        match.setStatus(MatchStatus.FINISHED);
        Match saved = matchRepository.save(match);

        // L'événement est écrit dans la même transaction (outbox) : le relais le publie ensuite vers RabbitMQ,
        // rating-service met à jour l'ELO de façon asynchrone.
        recordMatchFinished(saved, winnerId, loserId);
        return toResponse(saved);
    }

    @Transactional
    public MatchResponse cancel(Long id) {
        Match match = getMatch(id);
        if (match.getStatus() == MatchStatus.FINISHED || match.getStatus() == MatchStatus.CANCELLED) {
            throw new IllegalStateException("A FINISHED or CANCELLED match cannot be cancelled");
        }
        match.setStatus(MatchStatus.CANCELLED);
        return toResponse(matchRepository.save(match));
    }

    private void recordMatchFinished(Match match, String winnerId, String loserId) {
        MatchFinishedEvent event = new MatchFinishedEvent(
                match.getId(),
                match.getTournament() != null ? match.getTournament().getId() : null,
                match.getGameId(),
                match.getFirstPlayerId(), playerName(match.getFirstPlayerId()),
                match.getSecondPlayerId(), playerName(match.getSecondPlayerId()),
                match.getFirstPlayerScore(),
                match.getSecondPlayerScore(),
                winnerId,
                loserId,
                Instant.now()
        );
        outboxService.record(RabbitConfig.MATCH_FINISHED_KEY, "match-finished-" + match.getId(), event);
    }

    private Match getMatch(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match " + id + " not found"));
    }
}