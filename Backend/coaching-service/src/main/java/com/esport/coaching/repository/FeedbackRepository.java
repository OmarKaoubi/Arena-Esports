package com.esport.coaching.repository;

import com.esport.coaching.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    // Une réservation a-t-elle déjà un avis ?
    boolean existsByBookingId(Long bookingId);

    // Tous les avis d'un coach, du plus récent au plus ancien
    List<Feedback> findByCoachIdOrderByCreatedAtDesc(String coachId);

    List<Feedback> findByPlayerId(String playerId);

    // Note moyenne d'un coach (null s'il n'a aucun avis)
    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.coachId = :coachId")
    Double averageRating(@Param("coachId") String coachId);

    // ⬇️ NOUVEAU (étape 16) : note moyenne de TOUTE la plateforme
    @Query("SELECT AVG(f.rating) FROM Feedback f")
    Double globalAverageRating();
}
