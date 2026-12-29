package com.esport.match_tournament_service.notification;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByPlayerIdOrderByCreatedAtDescIdDesc(String playerId, Pageable pageable);

    long countByPlayerIdAndReadAtIsNull(String playerId);

    boolean existsByPlayerIdAndTournamentIdAndType(String playerId, Long tournamentId, NotificationType type);

    boolean existsByPlayerIdAndStreamId(String playerId, String streamId);

    boolean existsByPlayerIdAndBookingIdAndType(String playerId, Long bookingId, NotificationType type);

    boolean existsByPlayerIdAndApplicationIdAndType(String playerId, Long applicationId, NotificationType type);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.id = :id and n.playerId = :playerId and n.readAt is null")
    int markRead(Long id, String playerId, Instant now);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.playerId = :playerId and n.readAt is null")
    int markAllRead(String playerId, Instant now);

    @Modifying
    @Query("delete from Notification n where n.tournamentId = :tournamentId")
    void deleteAllForTournament(Long tournamentId);

    @Modifying
    @Query("delete from Notification n where n.playerId = :playerId")
    void deleteAllForPlayer(String playerId);
}
