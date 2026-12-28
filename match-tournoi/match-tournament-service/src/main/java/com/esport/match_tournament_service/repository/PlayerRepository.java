package com.esport.match_tournament_service.repository;

import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.enums.PlayerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, String> {

    /** Liste publique : les comptes supprimés n'y figurent plus. */
    @Query("select p from Player p where p.status <> com.esport.match_tournament_service.enums.PlayerStatus.DELETED "
            + "and (:q is null or lower(p.displayName) like lower(concat('%', :q, '%')) "
            + "or lower(p.username) like lower(concat('%', :q, '%')))")
    Page<Player> search(String q, Pageable pageable);

    /** Liste d'administration : sans filtre, les comptes supprimés sont masqués (filtre « Supprimés » pour les voir). */
    @Query("select p from Player p where ((:status is null and p.status <> com.esport.match_tournament_service.enums.PlayerStatus.DELETED) or p.status = :status) "
            + "and (:q is null or lower(p.displayName) like lower(concat('%', :q, '%')) "
            + "or lower(p.username) like lower(concat('%', :q, '%')) or lower(p.email) like lower(concat('%', :q, '%')))")
    Page<Player> adminSearch(String q, PlayerStatus status, Pageable pageable);

    @Query("select p.status from Player p where p.id = :id")
    Optional<PlayerStatus> findStatusById(String id);
}
