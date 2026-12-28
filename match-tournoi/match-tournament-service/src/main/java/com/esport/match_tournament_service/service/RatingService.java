package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.entity.PlayerRating;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.repository.PlayerRatingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RatingService {

    private static final int K_FACTOR = 32;

    private final PlayerRatingRepository playerRatingRepository;

    @Transactional
    public void updateRatings(Long gameId, Long winnerId, Long loserId) {
        PlayerRating winner = getOrCreate(winnerId, gameId);
        PlayerRating loser = getOrCreate(loserId, gameId);

        double expectedWinner = 1.0 / (1.0 + Math.pow(10, (loser.getElo() - winner.getElo()) / 400.0));
        double expectedLoser = 1.0 - expectedWinner;

        int newWinnerElo = (int) Math.round(winner.getElo() + K_FACTOR * (1.0 - expectedWinner));
        int newLoserElo = (int) Math.round(loser.getElo() + K_FACTOR * (0.0 - expectedLoser));

        winner.setElo(newWinnerElo);
        winner.setMatchesPlayed(winner.getMatchesPlayed() + 1);
        winner.setWins(winner.getWins() + 1);

        loser.setElo(newLoserElo);
        loser.setMatchesPlayed(loser.getMatchesPlayed() + 1);
        loser.setLosses(loser.getLosses() + 1);

        playerRatingRepository.save(winner);
        playerRatingRepository.save(loser);
    }

    @Transactional(readOnly = true)
    public List<PlayerRating> leaderboard(Long gameId, int limit) {
        return playerRatingRepository.findByGameIdOrderByEloDesc(gameId, PageRequest.of(0, Math.min(Math.max(limit, 1), 200)));
    }

    @Transactional(readOnly = true)
    public PlayerRating getRating(Long playerId, Long gameId) {
        return playerRatingRepository.findByPlayerIdAndGameId(playerId, gameId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No rating for player " + playerId + " in game " + gameId));
    }

    private PlayerRating getOrCreate(Long playerId, Long gameId) {
        return playerRatingRepository.findByPlayerIdAndGameId(playerId, gameId)
                .orElseGet(() -> playerRatingRepository.save(
                        PlayerRating.builder().playerId(playerId).gameId(gameId).build()));
    }
}