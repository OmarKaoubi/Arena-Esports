package com.esport.coaching.controller;

import com.esport.coaching.dto.CoachRatingResponse;
import com.esport.coaching.dto.FeedbackRequest;
import com.esport.coaching.dto.FeedbackResponse;
import com.esport.coaching.security.CurrentUser;
import com.esport.coaching.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/coaching")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    /**
     * 🔐 PLAYER uniquement : noter une séance terminée.
     * L'id du joueur vient du TOKEN (sub), jamais du body.
     */
    @PostMapping("/bookings/{bookingId}/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLAYER')")
    public FeedbackResponse create(@PathVariable Long bookingId,
                                   @Valid @RequestBody FeedbackRequest request) {
        return feedbackService.create(bookingId, CurrentUser.id(), request);
    }

    /**
     * 🌍 Public : avis + note moyenne d'un coach.
     * (déjà ouvert par "/api/coaching/coaches/**" dans SecurityConfig)
     */
    @GetMapping("/coaches/{coachId}/feedbacks")
    public CoachRatingResponse forCoach(@PathVariable String coachId) {
        return feedbackService.forCoach(coachId);
    }
}