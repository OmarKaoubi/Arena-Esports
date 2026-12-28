package com.esport.match_tournament_service.repository;

import com.esport.match_tournament_service.entity.Match;
import com.esport.match_tournament_service.enums.MatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByTournamentId(Long tournamentId);

    List<Match> findByFirstPlayerIdOrSecondPlayerId(Long firstPlayerId, Long secondPlayerId);

    boolean existsByTournamentIdAndStatusIn(Long tournamentId, Collection<MatchStatus> statuses);

    long countByStatus(MatchStatus status);

    @Query("select m from Match m where (:tournamentId is null or m.tournament.id = :tournamentId) "
            + "and (:status is null or m.status = :status)")
    Page<Match> search(Long tournamentId, MatchStatus status, Pageable pageable);

    @Query("select m.firstPlayerId from Match m where m.tournament.id = :tournamentId")
    List<Long> findFirstPlayerIds(Long tournamentId);

    @Query("select m.secondPlayerId from Match m where m.tournament.id = :tournamentId")
    List<Long> findSecondPlayerIds(Long tournamentId);
}
