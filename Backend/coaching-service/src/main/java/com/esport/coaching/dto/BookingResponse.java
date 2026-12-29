package com.esport.coaching.dto;

import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import com.esport.coaching.payment.SimulatedPaymentService;
import com.esport.coaching.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record BookingResponse(
        Long id,
        Long offerId,
        String offerTitle,
        Long slotId,
        String coachId,
        String coachName,          // ⬇️ NOUVEAU : nom du coach (pris dans l'offre)
        String playerId,
        LocalDateTime startAt,
        LocalDateTime endAt,
        BigDecimal price,
        BookingStatus status,
        PaymentStatus paymentStatus,
        String cancelReason,
        String cancelledBy,
        Instant createdAt,
        boolean simulatedPayment      // true : paiement simulé, aucun argent (voir SimulatedPaymentService)
) {
    public static BookingResponse from(Booking b) {
        return new BookingResponse(
                b.getId(), b.getOffer().getId(), b.getOffer().getTitle(), b.getSlotId(),
                b.getCoachId(), b.getOffer().getCoachName(), b.getPlayerId(),
                b.getStartAt(), b.getEndAt(), b.getPrice(),
                b.getStatus(), b.getPaymentStatus(), b.getCancelReason(), b.getCancelledBy(),
                b.getCreatedAt(),
                b.getPaymentId() != null && b.getPaymentId().startsWith(SimulatedPaymentService.PREFIX));
    }
}