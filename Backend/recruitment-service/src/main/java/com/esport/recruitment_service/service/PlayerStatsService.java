package com.esport.recruitment_service.service;

import com.esport.recruitment_service.dto.PlayerStatsResponse;
import com.esport.recruitment_service.entity.PlayerStats;
import com.esport.recruitment_service.entity.ProcessedMatch;
import com.esport.recruitment_service.messaging.MatchFinishedEvent;
import com.esport.recruitment_service.repository.PlayerStatsRepository;
import com.esport.recruitment_service.repository.ProcessedMatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerStatsService {

    private final PlayerStatsRepository repository;
    private final ProcessedMatchRepository processedMatches;

    /** Appelé par le listener RabbitMQ : met à jour les stats des deux joueurs du match. */
    @Transactional
    public void recordMatch(MatchFinishedEvent event) {
        if (event.gameId() == null) {
            return;
        }
        if (event.matchId() != null) {
            if (processedMatches.existsById(event.matchId())) {
                return;   // livré deux fois : déjà compté
            }
            processedMatches.save(new ProcessedMatch(event.matchId()));
        }
        update(event.firstPlayerId(), event);
        update(event.secondPlayerId(), event);
    }

    @Transactional(readOnly = true)
    public List<PlayerStatsResponse> find(String playerId, Long gameId) {
        List<PlayerStats> stats = gameId == null
                ? repository.findByPlayerId(playerId)
                : repository.findByPlayerIdAndGameId(playerId, gameId).stream().toList();
        return stats.stream().map(PlayerStatsResponse::from).toList();
    }

    private void update(String playerId, MatchFinishedEvent event) {
        if (playerId == null) {
            return;
        }
        PlayerStats stats = repository.findByPlayerIdAndGameId(playerId, event.gameId())
                .orElseGet(() -> PlayerStats.builder().playerId(playerId).gameId(event.gameId()).build());
        stats.setMatchesPlayed(stats.getMatchesPlayed() + 1);
        if (event.winnerId() != null) {
            if (event.winnerId().equals(playerId)) {
                stats.setWins(stats.getWins() + 1);
            } else {
                stats.setLosses(stats.getLosses() + 1);
            }
        }
        repository.save(stats);
    }
}
