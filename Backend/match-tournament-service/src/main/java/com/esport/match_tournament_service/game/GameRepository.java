package com.esport.match_tournament_service.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long> {

    List<Game> findAllByOrderById();

    Optional<Game> findBySlug(String slug);
}
