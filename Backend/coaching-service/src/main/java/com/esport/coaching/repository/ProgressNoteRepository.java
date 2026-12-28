package com.esport.coaching.repository;

import com.esport.coaching.entity.ProgressNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressNoteRepository extends JpaRepository<ProgressNote, Long> {

    // La séance a-t-elle déjà une fiche ?
    boolean existsByBookingId(Long bookingId);

    // La fiche d'une séance
    Optional<ProgressNote> findByBookingId(Long bookingId);

    // Historique de progression d'un joueur (du plus récent au plus ancien)
    List<ProgressNote> findByPlayerIdOrderByCreatedAtDesc(String playerId);
}