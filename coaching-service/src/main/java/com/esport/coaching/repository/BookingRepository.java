package com.esport.coaching.repository;

import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByPlayerIdOrderByStartAtDesc(String playerId);

    List<Booking> findByCoachIdOrderByStartAtDesc(String coachId);

    List<Booking> findByStatus(BookingStatus status);

    // ⬇️ NOUVEAU (étape 16) : statistiques admin
    long countByStatus(BookingStatus status);
}