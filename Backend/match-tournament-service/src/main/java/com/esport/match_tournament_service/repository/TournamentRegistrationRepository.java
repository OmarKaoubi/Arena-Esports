package com.esport.match_tournament_service.repository;

import com.esport.match_tournament_service.entity.TournamentRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface TournamentRegistrationRepository extends JpaRepository<TournamentRegistration, Long> {

    boolean existsByTournamentIdAndPlayerId(Long tournamentId, String playerId);

    long countByTournamentId(Long tournamentId);

    List<TournamentRegistration> findByTournamentIdOrderByRegisteredAtAscIdAsc(Long tournamentId);

    List<TournamentRegistration> findByPlayerId(String playerId);

    long countByPlayerId(String playerId);

    /** Inscriptions des autres participants aux tournois du joueur qui ont l'un de ces statuts. */
    @Query("select r from TournamentRegistration r join fetch r.tournament t where t.status in :statuses and r.playerId <> :playerId "
            + "and exists (select 1 from TournamentRegistration mine where mine.tournament = t and mine.playerId = :playerId) "
            + "order by t.id, r.id")
    List<TournamentRegistration> findOthersInTournamentsOf(String playerId, Collection<com.esport.match_tournament_service.enums.TournamentStatus> statuses);

    @Modifying
    @Query("delete from TournamentRegistration r where r.tournament.id = :tournamentId and r.playerId = :playerId")
    int deleteRegistration(Long tournamentId, String playerId);

    /** Retire un joueur des tournois pas encore commencés (brouillon / ouvert). */
    @Modifying
    @Query("delete from TournamentRegistration r where r.playerId = :playerId and r.tournament.id in "
            + "(select t.id from Tournament t where t.status in :statuses)")
    int deleteRegistrationsInTournaments(String playerId, Collection<com.esport.match_tournament_service.enums.TournamentStatus> statuses);

    @Modifying
    @Query("delete from TournamentRegistration r where r.tournament.id = :tournamentId")
    void deleteAllForTournament(Long tournamentId);

    @Query("select r.tournament.id, count(r) from TournamentRegistration r where r.tournament.id in :ids group by r.tournament.id")
    List<Object[]> countByTournamentIds(Collection<Long> ids);

    @Query("select r.tournament.id from TournamentRegistration r where r.playerId = :playerId and r.tournament.id in :ids")
    List<Long> findTournamentIdsRegistered(String playerId, Collection<Long> ids);
}
