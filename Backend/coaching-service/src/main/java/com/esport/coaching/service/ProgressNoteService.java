package com.esport.coaching.service;

import com.esport.coaching.dto.ProgressNoteRequest;
import com.esport.coaching.dto.ProgressNoteResponse;
import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import com.esport.coaching.entity.ProgressNote;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ForbiddenActionException;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.repository.BookingRepository;
import com.esport.coaching.repository.ProgressNoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProgressNoteService {

    private final ProgressNoteRepository noteRepository;
    private final BookingRepository bookingRepository;

    public ProgressNoteService(ProgressNoteRepository noteRepository,
                               BookingRepository bookingRepository) {
        this.noteRepository = noteRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Le coach écrit la fiche d'une séance.
     * Règles : 1) c'est SA séance  2) séance COMPLETED  3) pas déjà de fiche.
     */
    @Transactional
    public ProgressNoteResponse create(Long bookingId, String coachId, ProgressNoteRequest request) {
        Booking booking = findBooking(bookingId);

        // Règle 1 : seul le coach de la séance peut écrire la fiche (403)
        if (!booking.getCoachId().equals(coachId)) {
            throw new ForbiddenActionException("Vous ne pouvez écrire une fiche que pour vos propres séances");
        }

        // Règle 2 : la séance doit être terminée (409)
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessException("La séance doit être terminée (COMPLETED) pour écrire une fiche");
        }

        // Règle 3 : une seule fiche par séance (409)
        if (noteRepository.existsByBookingId(bookingId)) {
            throw new BusinessException("Cette séance a déjà une fiche : utilisez la modification (PUT)");
        }

        ProgressNote note = ProgressNote.builder()
                .bookingId(bookingId)
                .playerId(booking.getPlayerId())
                .coachId(coachId)
                .strengths(request.strengths())
                .toImprove(request.toImprove())
                .nextGoal(request.nextGoal())
                .build();

        return ProgressNoteResponse.from(noteRepository.save(note));
    }

    /** Le coach auteur modifie sa fiche. */
    @Transactional
    public ProgressNoteResponse update(Long noteId, String coachId, ProgressNoteRequest request) {
        ProgressNote note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Fiche de progression", noteId));

        if (!note.getCoachId().equals(coachId)) {
            throw new ForbiddenActionException("Vous ne pouvez modifier que vos propres fiches");
        }

        note.setStrengths(request.strengths());
        note.setToImprove(request.toImprove());
        note.setNextGoal(request.nextGoal());

        // ⬇️ MODIFIÉ : flush() écrit tout de suite en base → déclenche @PreUpdate,
        //    donc updatedAt est déjà à jour quand on construit la réponse
        noteRepository.flush();
        return ProgressNoteResponse.from(note);
    }

    /** Historique de progression du joueur connecté. */
    @Transactional(readOnly = true)
    public List<ProgressNoteResponse> myNotes(String playerId) {
        return noteRepository.findByPlayerIdOrderByCreatedAtDesc(playerId)
                .stream()
                .map(ProgressNoteResponse::from)
                .toList();
    }

    /** La fiche d'une séance : visible seulement par le joueur ou le coach de cette séance. */
    @Transactional(readOnly = true)
    public ProgressNoteResponse forBooking(Long bookingId, String userId) {
        Booking booking = findBooking(bookingId);

        boolean participant = booking.getPlayerId().equals(userId)
                || booking.getCoachId().equals(userId);
        if (!participant) {
            throw new ForbiddenActionException("Cette fiche est privée");
        }

        return noteRepository.findByBookingId(bookingId)
                .map(ProgressNoteResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Fiche de progression", bookingId));
    }

    private Booking findBooking(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", bookingId));
    }
}