package com.esport.rating_service.service;

import com.esport.rating_service.dto.RatingRequest;
import com.esport.rating_service.dto.RatingResponse;
import com.esport.rating_service.entity.PlayerRating;
import com.esport.rating_service.entity.ProcessedMatch;
import com.esport.rating_service.exception.ResourceNotFoundException;
import com.esport.rating_service.messaging.MatchFinishedEvent;
import com.esport.rating_service.repository.PlayerRatingRepository;
import com.esport.rating_service.repository.ProcessedMatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RatingService {

    static final int K_FACTOR = 32;

    private final PlayerRatingRepository ratingRepository;
    private final ProcessedMatchRepository processedMatchRepository;

    /**
     * Applique un match terminé. Idempotent : un match déjà traité est ignoré (la livraison RabbitMQ
     * et le relais outbox sont « au moins une fois »). Renvoie {@code false} si ignoré.
     */
    @Transactional
    public boolean apply(MatchFinishedEvent e) {
        if (processedMatchRepository.existsById(e.matchId())) {
            return false;
        }
        processedMatchRepository.saveAndFlush(new ProcessedMatch(e.matchId()));

        PlayerRating winner = getOrCreate(e.winnerId(), e.gameId());
        PlayerRating loser = getOrCreate(e.loserId(), e.gameId());
        winner.setDisplayName(nameOf(e, e.winnerId(), winner.getDisplayName()));
        loser.setDisplayName(nameOf(e, e.loserId(), loser.getDisplayName()));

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

        ratingRepository.save(winner);
        ratingRepository.save(loser);
        return true;
    }

    /** Nom affiché modifié (ou compte anonymisé) côté joueurs : on met à jour la copie du nom. Idempotent. */
    @Transactional
    public int rename(String playerId, String displayName) {
        return ratingRepository.updateDisplayName(playerId, displayName);
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> leaderboard(Long gameId, int limit) {
        return ratingRepository.findByGameIdOrderByEloDesc(gameId, PageRequest.of(0, Math.min(Math.max(limit, 1), 200)))
                .stream().map(RatingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RatingResponse getRating(String playerId, Long gameId) {
        return RatingResponse.from(find(playerId, gameId));
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> ratingsOfPlayer(String playerId) {
        return ratingRepository.findByPlayerIdOrderByGameId(playerId).stream().map(RatingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> batch(Long gameId, Collection<String> playerIds) {
        if (playerIds.isEmpty()) return List.of();
        return ratingRepository.findByGameIdAndPlayerIdIn(gameId, playerIds).stream().map(RatingResponse::from).toList();
    }

    @Transactional
    public RatingResponse create(RatingRequest request) {
        if (ratingRepository.findByPlayerIdAndGameId(request.playerId(), request.gameId()).isPresent()) {
            throw new IllegalStateException("Ce joueur est déjà classé sur ce jeu");
        }
        return RatingResponse.from(ratingRepository.saveAndFlush(PlayerRating.builder()
                .playerId(request.playerId()).displayName(request.playerName())
                .gameId(request.gameId()).elo(request.elo()).build()));
    }

    @Transactional
    public RatingResponse correct(String playerId, Long gameId, int elo) {
        PlayerRating rating = find(playerId, gameId);
        rating.setElo(elo);
        return RatingResponse.from(ratingRepository.saveAndFlush(rating));
    }

    @Transactional
    public void delete(String playerId, Long gameId) {
        ratingRepository.delete(find(playerId, gameId));
    }

    private PlayerRating find(String playerId, Long gameId) {
        return ratingRepository.findByPlayerIdAndGameId(playerId, gameId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun classement pour le joueur " + playerId + " sur le jeu " + gameId));
    }

    private PlayerRating getOrCreate(String playerId, Long gameId) {
        return ratingRepository.findByPlayerIdAndGameId(playerId, gameId)
                .orElseGet(() -> ratingRepository.save(PlayerRating.builder().playerId(playerId).gameId(gameId).build()));
    }

    private static String nameOf(MatchFinishedEvent e, String playerId, String current) {
        String name = playerId.equals(e.firstPlayerId()) ? e.firstPlayerName() : e.secondPlayerName();
        return name != null && !name.isBlank() ? name : current;
    }
}
