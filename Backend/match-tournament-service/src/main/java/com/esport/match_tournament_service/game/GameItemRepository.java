package com.esport.match_tournament_service.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameItemRepository extends JpaRepository<GameItem, Long> {

    List<GameItem> findByGameIdOrderById(Long gameId);

    void deleteByGameId(Long gameId);
}
