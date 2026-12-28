package com.esport.recruitment_service.repository;

import com.esport.recruitment_service.entity.PlayerStats;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerStatsRepository extends JpaRepository<PlayerStats, Long> {

    Optional<PlayerStats> findByPlayerIdAndGameId(Long playerId, Long gameId);

    List<PlayerStats> findByPlayerId(Long playerId);
}
