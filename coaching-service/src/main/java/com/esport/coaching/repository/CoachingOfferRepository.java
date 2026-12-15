package com.esport.coaching.repository;

import com.esport.coaching.entity.CoachingOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CoachingOfferRepository extends JpaRepository<CoachingOffer, Long> {

    List<CoachingOffer> findByCoachIdAndActiveTrue(String coachId);

    // ⬇️ NOUVEAU (étape 16) : statistiques admin
    long countByActiveTrue();
}