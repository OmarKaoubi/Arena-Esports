package com.esport.match_tournament_service.repository;

import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.enums.TournamentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {

    long countByStatus(TournamentStatus status);

    long countByGameId(Long gameId);

    boolean existsByGameId(Long gameId);

    /** [gameId, nombre de tournois] */
    @Query("select t.gameId, count(t) from Tournament t group by t.gameId")
    List<Object[]> countByGame();

    /** Tournois au statut donné dont le début est dans l'intervalle ]from, to] (pour les notifications « va commencer »). */
    @Query("select t from Tournament t where t.status = :status and t.startDate is not null "
            + "and t.startDate > :from and t.startDate <= :to")
    List<Tournament> findUpcoming(TournamentStatus status, LocalDateTime from, LocalDateTime to);

    @Query("select t from Tournament t where (:status is null or t.status = :status) and (:gameId is null or t.gameId = :gameId) "
            + "and (:q is null or lower(t.name) like lower(concat('%', :q, '%')))")
    Page<Tournament> search(TournamentStatus status, Long gameId, String q, Pageable pageable);

    /**
     * Incrémente la version du tournoi à chaque inscription / génération de bracket : deux opérations concurrentes
     * entrent en conflit (409) au lieu de dépasser maxParticipants. Pas de FOR UPDATE, compatible MySQL et MariaDB.
     */
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select t from Tournament t where t.id = :id")
    Optional<Tournament> lockById(Long id);
}
