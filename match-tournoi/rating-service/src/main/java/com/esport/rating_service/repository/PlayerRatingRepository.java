package com.esport.rating_service.repository;

import com.esport.rating_service.entity.PlayerRating;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlayerRatingRepository extends JpaRepository<PlayerRating, Long> {

    Optional<PlayerRating> findByPlayerIdAndGameId(String playerId, Long gameId);

    List<PlayerRating> findByGameIdOrderByEloDesc(Long gameId, Pageable pageable);

    List<PlayerRating> findByPlayerIdOrderByGameId(String playerId);

    @Modifying
    @Query("update PlayerRating r set r.displayName = :name where r.playerId = :playerId")
    int updateDisplayName(String playerId, String name);

    List<PlayerRating> findByGameIdAndPlayerIdIn(Long gameId, Collection<String> playerIds);
}
