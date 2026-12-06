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
import com.esport.coaching.repository.AvailabilitySlotRepository;
import com.esport.coaching.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final OfferService offerService;
    private final AvailabilityService availabilityService;
    private final PaymentClient paymentClient;           // ⬇️ NOUVEAU : client Feign vers payment-service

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

        // --- ⬇️ NOUVEAU : appel SYNCHRONE Coaching → Profile (le coach est-il validé ?) ---
        offerService.ensureCoachValidated(offer.getCoachId());

        // --- On bloque le créneau ---
        slot.setBooked(true);

        // --- On enregistre la réservation (une "photo" des infos) ---
        // save() AVANT le paiement : on a besoin de l'id de la réservation
        Booking booking = bookingRepository.save(Booking.builder()
                .offer(offer)
                .slotId(slot.getId())
                .coachId(offer.getCoachId())
                .playerId(playerId)
                .startAt(slot.getStartAt())
                .endAt(slot.getEndAt())
                .price(offer.getPrice())
                .build());

        // --- ⬇️ NOUVEAU : appel SYNCHRONE Coaching → Payment ---
        PaymentResponse payment = paymentClient.pay(new PaymentRequest(
                "COACHING", booking.getId(), playerId, offer.getCoachId(), offer.getPrice(), "TND"));

        booking.setPaymentId(payment.paymentId());
        switch (payment.status()) {
            case "SUCCEEDED" -> booking.setPaymentStatus(PaymentStatus.PAID);
            case "FAILED"    -> throw new BusinessException("Paiement refusé");   // → rollback complet
            default          -> booking.setPaymentStatus(PaymentStatus.UNPAID);  // PENDING : on attendra RabbitMQ
        }

        return BookingResponse.from(booking);
    }

    // ================= COACH : confirmer =================
    public BookingResponse confirm(String coachId, Long bookingId) {
        Booking b = findForCoach(coachId, bookingId);
        b.confirm();
        return BookingResponse.from(b);
    }

    // ================= COACH : terminer =================
    public BookingResponse complete(String coachId, Long bookingId) {
        Booking b = findForCoach(coachId, bookingId);
        b.complete(LocalDateTime.now());
        return BookingResponse.from(b);
    }

    // ================= JOUEUR ou COACH : annuler =================
    public BookingResponse cancel(String userId, Long bookingId, String reason) {
        Booking b = find(bookingId);
        String by;
        if (b.getPlayerId().equals(userId)) by = "PLAYER";
        else if (b.getCoachId().equals(userId)) by = "COACH";
        else throw new ForbiddenActionException("Vous ne participez pas à cette réservation");

        b.cancel(by, reason);
        // On libère le créneau
        slotRepository.findById(b.getSlotId()).ifPresent(s -> s.setBooked(false));
        return BookingResponse.from(b);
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
}