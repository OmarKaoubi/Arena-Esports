package com.esport.match_tournament_service.repository;

import com.esport.match_tournament_service.entity.PlayerRating;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PlayerRatingRepository extends JpaRepository<PlayerRating, Long> {

    Optional<PlayerRating> findByPlayerIdAndGameId(Long playerId, Long gameId);

    List<PlayerRating> findByGameIdOrderByEloDesc(Long gameId, Pageable pageable);

    @Query("select count(distinct r.playerId) from PlayerRating r")
    long countPlayers();
}
