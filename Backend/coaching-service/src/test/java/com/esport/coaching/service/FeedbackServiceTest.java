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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires de FeedbackService avec Mockito :
 * les repositories sont des "faux" (mocks), aucune base de données.
 */
@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    private static final String PLAYER = "player-uuid";
    private static final String COACH = "coach-uuid";

    @Mock
    private FeedbackRepository feedbackRepository;

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private FeedbackService feedbackService;

    private Booking booking;
    private final FeedbackRequest request = new FeedbackRequest(5, "Super coach !");

    @BeforeEach
    void setUp() {
        booking = new Booking();
        booking.setPlayerId(PLAYER);
        booking.setCoachId(COACH);
        booking.setStatus(BookingStatus.COMPLETED);
    }

    @Test
    @DisplayName("create : séance COMPLETED de ce joueur → avis enregistré")
    void create_ok() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(feedbackRepository.existsByBookingId(1L)).thenReturn(false);
        // save() renvoie simplement l'objet qu'on lui donne
        when(feedbackRepository.save(any(Feedback.class))).thenAnswer(inv -> inv.getArgument(0));

        FeedbackResponse response = feedbackService.create(1L, PLAYER, request);

        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.playerId()).isEqualTo(PLAYER);
        assertThat(response.coachId()).isEqualTo(COACH);   // coach récupéré depuis la réservation
        verify(feedbackRepository).save(any(Feedback.class));
    }

    @Test
    @DisplayName("create : réservation inexistante → ResourceNotFoundException (404)")
    void create_bookingNotFound() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> feedbackService.create(99L, PLAYER, request))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    @DisplayName("Règle 1 : un autre joueur ne peut pas noter → ForbiddenActionException (403)")
    void create_notOwner() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> feedbackService.create(1L, "autre-joueur", request))
                .isInstanceOf(ForbiddenActionException.class);
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    @DisplayName("Règle 2 : séance pas terminée → BusinessException (409)")
    void create_notCompleted() {
        booking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> feedbackService.create(1L, PLAYER, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("terminée");
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    @DisplayName("Règle 3 : déjà notée → BusinessException (409)")
    void create_alreadyRated() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(feedbackRepository.existsByBookingId(1L)).thenReturn(true);

        assertThatThrownBy(() -> feedbackService.create(1L, PLAYER, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("déjà");
        verify(feedbackRepository, never()).save(any());
    }

    @Test
    @DisplayName("forCoach : moyenne arrondie à 1 décimale + nombre d'avis")
    void forCoach_averageRounded() {
        Feedback f1 = Feedback.builder().bookingId(1L).playerId(PLAYER).coachId(COACH).rating(5).build();
        Feedback f2 = Feedback.builder().bookingId(2L).playerId(PLAYER).coachId(COACH).rating(4).build();
        when(feedbackRepository.findByCoachIdOrderByCreatedAtDesc(COACH)).thenReturn(List.of(f1, f2));
        when(feedbackRepository.averageRating(COACH)).thenReturn(4.666);

        CoachRatingResponse response = feedbackService.forCoach(COACH);

        assertThat(response.totalReviews()).isEqualTo(2);
        assertThat(response.averageRating()).isEqualTo(4.7);
    }

    @Test
    @DisplayName("forCoach : aucun avis → moyenne null")
    void forCoach_noReviews() {
        when(feedbackRepository.findByCoachIdOrderByCreatedAtDesc(COACH)).thenReturn(List.of());
        when(feedbackRepository.averageRating(COACH)).thenReturn(null);

        CoachRatingResponse response = feedbackService.forCoach(COACH);

        assertThat(response.totalReviews()).isZero();
        assertThat(response.averageRating()).isNull();
    }

    @Test
    @DisplayName("compte supprimé : l'avis reste, le nom du joueur disparaît")
    void anonymize() {
        Feedback feedback = Feedback.builder().playerId(PLAYER).playerName("player").rating(5).comment("Super coach !").build();
        when(feedbackRepository.findByPlayerId(PLAYER)).thenReturn(List.of(feedback));

        feedbackService.anonymize(PLAYER);

        assertThat(feedback.getPlayerName()).isNull();
        assertThat(feedback.getRating()).isEqualTo(5);
    }
}
