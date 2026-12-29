package com.esport.coaching.repository;

import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByPlayerIdOrderByStartAtDesc(String playerId);

    List<Booking> findByCoachIdOrderByStartAtDesc(String coachId);

    List<Booking> findByStatus(BookingStatus status);

    /** Séances à venir d'un compte, comme joueur ou comme coach. */
    @Query("select b from Booking b where (b.playerId = :userId or b.coachId = :userId) and b.startAt > :now and b.status in :statuses")
    List<Booking> findUpcomingOf(@Param("userId") String userId, @Param("now") LocalDateTime now,
                                 @Param("statuses") List<BookingStatus> statuses);

    // ⬇️ NOUVEAU (étape 16) : statistiques admin
    long countByStatus(BookingStatus status);
}