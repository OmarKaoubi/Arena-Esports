package com.esport.coaching.controller;

import com.esport.coaching.dto.ProgressNoteRequest;
import com.esport.coaching.dto.ProgressNoteResponse;
import com.esport.coaching.security.CurrentUser;
import com.esport.coaching.service.ProgressNoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Fiches de progression : PRIVÉES (jamais publiques).
 * L'identité vient toujours du token (CurrentUser.id() = sub).
 */
@RestController
@RequestMapping("/api/coaching")
public class ProgressNoteController {

    private final ProgressNoteService noteService;

    public ProgressNoteController(ProgressNoteService noteService) {
        this.noteService = noteService;
    }

    /** 🔐 COACH : écrire la fiche d'une séance terminée. */
    @PostMapping("/bookings/{bookingId}/progress-note")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('COACH')")
    public ProgressNoteResponse create(@PathVariable Long bookingId,
                                       @Valid @RequestBody ProgressNoteRequest request) {
        return noteService.create(bookingId, CurrentUser.id(), request);
    }

    /** 🔐 COACH auteur : modifier sa fiche. */
    @PutMapping("/progress-notes/{noteId}")
    @PreAuthorize("hasRole('COACH')")
    public ProgressNoteResponse update(@PathVariable Long noteId,
                                       @Valid @RequestBody ProgressNoteRequest request) {
        return noteService.update(noteId, CurrentUser.id(), request);
    }

    /** 🔐 PLAYER : mon historique de progression. */
    @GetMapping("/progress-notes/me")
    @PreAuthorize("hasRole('PLAYER')")
    public List<ProgressNoteResponse> myNotes() {
        return noteService.myNotes(CurrentUser.id());
    }

    /** 🔐 Joueur OU coach de la séance (vérifié dans le service). */
    @GetMapping("/bookings/{bookingId}/progress-note")
    public ProgressNoteResponse forBooking(@PathVariable Long bookingId) {
        return noteService.forBooking(bookingId, CurrentUser.id());
    }
}