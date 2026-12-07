package com.esport.coaching.service;

import com.esport.coaching.client.PaymentClient;
import com.esport.coaching.client.PaymentRequest;
import com.esport.coaching.client.PaymentResponse;
import com.esport.coaching.dto.BookingRequest;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.entity.*;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ForbiddenActionException;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.messaging.CoachingEvents;
import com.esport.coaching.messaging.CoachingEvents.CoachingBooked;
import com.esport.coaching.messaging.CoachingEvents.CoachingCancelled;
import com.esport.coaching.messaging.CoachingEvents.CoachingCompleted;
import com.esport.coaching.messaging.CoachingEvents.CoachingConfirmed;
import com.esport.coaching.repository.AvailabilitySlotRepository;
import com.esport.coaching.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final OfferService offerService;
    private final AvailabilityService availabilityService;
    private final PaymentClient paymentClient;
    private final ApplicationEventPublisher events;      // ⬇️ NOUVEAU : pour annoncer les événements

    // ================= JOUEUR : réserver =================
    public BookingResponse book(String playerId, BookingRequest req) {
        CoachingOffer offer = offerService.find(req.offerId());
        AvailabilitySlot slot = availabilityService.find(req.slotId());

        // --- Règles métier ---
        if (!offer.isActive())
            throw new BusinessException("Cette offre n'est plus disponible");
        if (offer.getCoachId().equals(playerId))
            throw new BusinessException("Vous ne pouvez pas réserver votre propre offre");
        if (!slot.getCoachId().equals(offer.getCoachId()))
            throw new BusinessException("Ce créneau n'appartient pas au coach de cette offre");
        if (slot.isBooked())
            throw new BusinessException("Ce créneau est déjà réservé");
        if (slot.getStartAt().isBefore(LocalDateTime.now()))
            throw new BusinessException("Ce créneau est déjà passé");

        // --- Appel SYNCHRONE Coaching → Profile ---
        offerService.ensureCoachValidated(offer.getCoachId());

        // --- On bloque le créneau et on enregistre la réservation ---
        slot.setBooked(true);
        Booking booking = bookingRepository.save(Booking.builder()
                .offer(offer)
                .slotId(slot.getId())
                .coachId(offer.getCoachId())
                .playerId(playerId)
                .startAt(slot.getStartAt())
                .endAt(slot.getEndAt())
                .price(offer.getPrice())
                .build());

        // --- Appel SYNCHRONE Coaching → Payment ---
        PaymentResponse payment = paymentClient.pay(new PaymentRequest(
                "COACHING", booking.getId(), playerId, offer.getCoachId(), offer.getPrice(), "TND"));

        booking.setPaymentId(payment.paymentId());
        switch (payment.status()) {
            case "SUCCEEDED" -> booking.setPaymentStatus(PaymentStatus.PAID);
            case "FAILED"    -> throw new BusinessException("Paiement refusé");
            default          -> booking.setPaymentStatus(PaymentStatus.UNPAID);
        }

        // ⬇️ NOUVEAU : événement ASYNCHRONE (envoyé à RabbitMQ après le commit)
        publish(CoachingEvents.BOOKED, new CoachingBooked(
                booking.getId(), booking.getCoachId(), playerId, offer.getId(),
                offer.getTitle(), booking.getStartAt(), booking.getPrice(), Instant.now()));

        return BookingResponse.from(booking);
    }

    // ================= COACH : confirmer =================
    public BookingResponse confirm(String coachId, Long bookingId) {
        Booking b = findForCoach(coachId, bookingId);
        b.confirm();
        // ⬇️ NOUVEAU
        publish(CoachingEvents.CONFIRMED, new CoachingConfirmed(
                b.getId(), b.getCoachId(), b.getPlayerId(), b.getStartAt(), Instant.now()));
        return BookingResponse.from(b);
    }

    // ================= COACH : terminer =================
    public BookingResponse complete(String coachId, Long bookingId) {
        Booking b = findForCoach(coachId, bookingId);
        b.complete(LocalDateTime.now());
        // ⬇️ NOUVEAU : engagement-service donnera de l'XP au joueur
        publish(CoachingEvents.COMPLETED, new CoachingCompleted(
                b.getId(), b.getCoachId(), b.getPlayerId(), b.getOffer().getGameId(),
                b.getOffer().getDurationMinutes(), Instant.now()));
        return BookingResponse.from(b);
    }

    // ================= JOUEUR ou COACH : annuler =================
    public BookingResponse cancel(String userId, Long bookingId, String reason) {
        Booking b = find(bookingId);
        String by;
        if (b.getPlayerId().equals(userId)) by = "PLAYER";
        else if (b.getCoachId().equals(userId)) by = "COACH";
        else throw new ForbiddenActionException("Vous ne participez pas à cette réservation");
        doCancel(b, by, reason);
        return BookingResponse.from(b);
    }

    // ================= Paiement asynchrone (appelé par RabbitMQ, étape 11.5) =================
    public void applyPaymentResult(Long bookingId, String paymentId, String status) {
        Booking b = bookingRepository.findById(bookingId).orElse(null);
        if (b == null) {
            log.warn("Paiement reçu pour une réservation inconnue : {}", bookingId);
            return;
        }
        b.setPaymentId(paymentId);
        if ("SUCCEEDED".equals(status)) {
            b.setPaymentStatus(PaymentStatus.PAID);
        } else if ("FAILED".equals(status) && b.getStatus() == BookingStatus.PENDING) {
            b.setPaymentStatus(PaymentStatus.FAILED);
            doCancel(b, "SYSTEM", "Paiement échoué");
        }
    }

    // ================= Lecture =================
    @Transactional(readOnly = true)
    public List<BookingResponse> forPlayer(String playerId) {
        return bookingRepository.findByPlayerIdOrderByStartAtDesc(playerId).stream()
                .map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> forCoach(String coachId) {
        return bookingRepository.findByCoachIdOrderByStartAtDesc(coachId).stream()
                .map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(String userId, Long id) {
        Booking b = find(id);
        if (!b.getPlayerId().equals(userId) && !b.getCoachId().equals(userId))
            throw new ForbiddenActionException("Accès refusé à cette réservation");
        return BookingResponse.from(b);
    }

    // ================= Utilitaires =================
    public Booking find(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));
    }

    private Booking findForCoach(String coachId, Long id) {
        Booking b = find(id);
        if (!b.getCoachId().equals(coachId))
            throw new ForbiddenActionException("Cette réservation ne vous concerne pas");
        return b;
    }

    // ⬇️ NOUVEAU : annulation commune (joueur, coach ou système) + événement
    private void doCancel(Booking b, String by, String reason) {
        b.cancel(by, reason);
        slotRepository.findById(b.getSlotId()).ifPresent(s -> s.setBooked(false));   // libère le créneau
        publish(CoachingEvents.CANCELLED, new CoachingCancelled(
                b.getId(), b.getCoachId(), b.getPlayerId(), by, reason, b.getPaymentId(), Instant.now()));
    }

    // ⬇️ NOUVEAU : annonce l'événement à Spring ; EventPublisher l'enverra APRÈS le commit
    private void publish(String routingKey, Object payload) {
        events.publishEvent(new CoachingEvents.Outgoing(routingKey, payload));
    }
}