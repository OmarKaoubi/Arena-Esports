package com.esport.match_tournament_service.repository;

import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.enums.TournamentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {

    List<Tournament> findByStatus(TournamentStatus status);

    List<Tournament> findByGameId(Long gameId);

    long countByStatus(TournamentStatus status);

    @Query("select t from Tournament t where (:status is null or t.status = :status) "
            + "and (:q is null or lower(t.name) like lower(concat('%', :q, '%')))")
    Page<Tournament> search(TournamentStatus status, String q, Pageable pageable);
}
