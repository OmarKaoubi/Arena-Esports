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

    boolean existsByGameId(Long gameId);

    List<Match> findByTournamentIdOrderByIdAsc(Long tournamentId);

    boolean existsByTournamentId(Long tournamentId);

    boolean existsByTournamentIdAndStatusIn(Long tournamentId, Collection<MatchStatus> statuses);

    long countByStatus(MatchStatus status);

    @Query("select count(m) > 0 from Match m where m.tournament.id = :tournamentId "
            + "and (m.firstPlayerId = :playerId or m.secondPlayerId = :playerId)")
    boolean playerHasMatchInTournament(Long tournamentId, String playerId);

    @Query("select count(m) > 0 from Match m where (m.firstPlayerId = :playerId or m.secondPlayerId = :playerId) "
            + "and m.status in (com.esport.match_tournament_service.enums.MatchStatus.SCHEDULED, com.esport.match_tournament_service.enums.MatchStatus.LIVE)")
    boolean playerHasUnfinishedMatch(String playerId);

    @Query("select m from Match m where (:tournamentId is null or m.tournament.id = :tournamentId) "
            + "and (:status is null or m.status = :status) "
            + "and (:playerId is null or m.firstPlayerId = :playerId or m.secondPlayerId = :playerId)")
    Page<Match> search(Long tournamentId, MatchStatus status, String playerId, Pageable pageable);
}
