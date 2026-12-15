package com.esport.coaching.service;

import com.esport.coaching.dto.AdminStatsResponse;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.dto.OfferResponse;
import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import com.esport.coaching.entity.CoachingOffer;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.repository.BookingRepository;
import com.esport.coaching.repository.CoachingOfferRepository;
import com.esport.coaching.repository.FeedbackRepository;
import com.esport.coaching.repository.ProgressNoteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fonctions réservées à l'ADMIN : supervision et modération. */
@Service
public class AdminService {

    private final CoachingOfferRepository offerRepository;
    private final BookingRepository bookingRepository;
    private final FeedbackRepository feedbackRepository;
    private final ProgressNoteRepository noteRepository;

    public AdminService(CoachingOfferRepository offerRepository,
                        BookingRepository bookingRepository,
                        FeedbackRepository feedbackRepository,
                        ProgressNoteRepository noteRepository) {
        this.offerRepository = offerRepository;
        this.bookingRepository = bookingRepository;
        this.feedbackRepository = feedbackRepository;
        this.noteRepository = noteRepository;
    }

    /** 📊 Statistiques globales du coaching. */
    @Transactional(readOnly = true)
    public AdminStatsResponse stats() {
        // Nombre de réservations pour CHAQUE statut (PENDING, CONFIRMED, COMPLETED, CANCELLED)
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            byStatus.put(status.name(), bookingRepository.countByStatus(status));
        }

        Double average = feedbackRepository.globalAverageRating();
        Double rounded = (average == null) ? null : Math.round(average * 10) / 10.0;

        return new AdminStatsResponse(
                offerRepository.count(),
                offerRepository.countByActiveTrue(),
                bookingRepository.count(),
                byStatus,
                feedbackRepository.count(),
                rounded,
                noteRepository.count()
        );
    }

    /** 📋 Toutes les réservations (filtre optionnel par statut). */
    @Transactional(readOnly = true)
    public List<BookingResponse> allBookings(BookingStatus status) {
        List<Booking> bookings = (status == null)
                ? bookingRepository.findAll(Sort.by(Sort.Direction.DESC, "startAt"))
                : bookingRepository.findByStatus(status);

        return bookings.stream()
                .map(BookingResponse::from)
                .toList();
    }

    /** 🚫 Modération : désactiver n'importe quelle offre (même celle d'un autre coach). */
    @Transactional
    public OfferResponse deactivateOffer(Long offerId) {
        CoachingOffer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offre", offerId));

        offer.setActive(false);   // dirty checking : enregistré au commit
        return OfferResponse.from(offer);
    }
}