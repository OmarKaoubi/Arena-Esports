package com.esport.match_tournament_service;

import com.esport.match_tournament_service.entity.PlayerRating;
import com.esport.match_tournament_service.repository.PlayerRatingRepository;
import com.esport.match_tournament_service.service.RatingService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class RatingServiceTest {

    private final PlayerRatingRepository repo = Mockito.mock(PlayerRatingRepository.class);
    private final RatingService service = new RatingService(repo);

    @Test
    void equalPlayersMoveBy16Points() {
        PlayerRating w = PlayerRating.builder().playerId(1L).gameId(1L).build();
        PlayerRating l = PlayerRating.builder().playerId(2L).gameId(1L).build();
        when(repo.findByPlayerIdAndGameId(1L, 1L)).thenReturn(Optional.of(w));
        when(repo.findByPlayerIdAndGameId(2L, 1L)).thenReturn(Optional.of(l));
        when(repo.save(any(PlayerRating.class))).thenAnswer(i -> i.getArgument(0));

        service.updateRatings(1L, 1L, 2L);

        assertEquals(1016, w.getElo());
        assertEquals(984, l.getElo());
        assertEquals(1, w.getWins());
        assertEquals(1, l.getLosses());
        assertEquals(1, w.getMatchesPlayed());
    }

    @Test
    void upsetGivesMorePointsToUnderdog() {
        PlayerRating underdog = PlayerRating.builder().playerId(1L).gameId(1L).elo(1000).build();
        PlayerRating favourite = PlayerRating.builder().playerId(2L).gameId(1L).elo(1400).build();
        when(repo.findByPlayerIdAndGameId(1L, 1L)).thenReturn(Optional.of(underdog));
        when(repo.findByPlayerIdAndGameId(2L, 1L)).thenReturn(Optional.of(favourite));
        when(repo.save(any(PlayerRating.class))).thenAnswer(i -> i.getArgument(0));

        service.updateRatings(1L, 1L, 2L);

        assertEquals(1029, underdog.getElo());
        assertEquals(1371, favourite.getElo());
    }
}
