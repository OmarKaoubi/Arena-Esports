package com.esport.coaching.service;

import com.esport.coaching.dto.CoachRatingResponse;
import com.esport.coaching.dto.FeedbackRequest;
import com.esport.coaching.dto.FeedbackResponse;
import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import com.esport.coaching.entity.Feedback;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ForbiddenActionException;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.repository.BookingRepository;
import com.esport.coaching.repository.FeedbackRepository;
import org.springframework.security.core.Authentication;                                          // ⬇️ NOUVEAU
import org.springframework.security.core.context.SecurityContextHolder;                           // ⬇️ NOUVEAU
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken; // ⬇️ NOUVEAU
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final BookingRepository bookingRepository;

    public FeedbackService(FeedbackRepository feedbackRepository,
                           BookingRepository bookingRepository) {
        this.feedbackRepository = feedbackRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Un joueur note une séance.
     * Règles : 1) c'est SA réservation  2) la séance est COMPLETED  3) pas déjà notée.
     */
    @Transactional
    public FeedbackResponse create(Long bookingId, String playerId, FeedbackRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", bookingId));

        // Règle 1 : seul le joueur de la réservation peut la noter (403)
        if (!booking.getPlayerId().equals(playerId)) {
            throw new ForbiddenActionException("Vous ne pouvez noter que vos propres séances");
        }

        // Règle 2 : la séance doit être terminée (409)
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessException("La séance doit être terminée (COMPLETED) pour être notée");
        }

        // Règle 3 : une seule note par réservation (409)
        if (feedbackRepository.existsByBookingId(bookingId)) {
            throw new BusinessException("Cette séance a déjà été notée");
        }

        Feedback feedback = Feedback.builder()
                .bookingId(bookingId)
                .playerId(playerId)
                .playerName(currentUsername())           // ⬇️ NOUVEAU : "player1" (jeton Keycloak)
                .coachId(booking.getCoachId())
                .rating(request.rating())
                .comment(request.comment())
                .build();

        return FeedbackResponse.from(feedbackRepository.save(feedback));
    }

    /** Compte supprimé : les avis (publics) restent dans la note du coach, mais sans le nom du joueur. */
    @Transactional
    public void anonymize(String playerId) {
        feedbackRepository.findByPlayerId(playerId).forEach(f -> f.setPlayerName(null));
    }

    /** Avis publics d'un coach + sa note moyenne (arrondie à 1 décimale). */
    @Transactional(readOnly = true)
    public CoachRatingResponse forCoach(String coachId) {
        List<FeedbackResponse> feedbacks = feedbackRepository
                .findByCoachIdOrderByCreatedAtDesc(coachId)
                .stream()
                .map(FeedbackResponse::from)
                .toList();

        Double average = feedbackRepository.averageRating(coachId);
        Double rounded = (average == null) ? null : Math.round(average * 10) / 10.0;

        return new CoachRatingResponse(coachId, rounded, feedbacks.size(), feedbacks);
    }

    // ⬇️ NOUVEAU — nom d'utilisateur du joueur connecté (claim "preferred_username" du jeton Keycloak)
    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth instanceof JwtAuthenticationToken jwt) ? jwt.getToken().getClaimAsString("preferred_username") : null;
    }
}
