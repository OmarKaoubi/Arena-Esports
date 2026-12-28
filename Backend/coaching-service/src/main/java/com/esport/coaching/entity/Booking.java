package com.esport.coaching.entity;

import com.esport.coaching.exception.BusinessException;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private CoachingOffer offer;

    @Column(nullable = false)
    private Long slotId;

    @Column(nullable = false)
    private String coachId;

    @Column(nullable = false)
    private String playerId;          // identifiant Keycloak (UUID, claim "sub")

    // ⬇️ NOUVEAU : numéro du joueur (claim "player_id") compris par wallet-service.
    // Pas "nullable = false" : les anciens tests (BookingTest) créent des réservations sans lui.
    private Long playerNumber;

    @Column(nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private LocalDateTime endAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BookingStatus status = BookingStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    private String paymentId;
    private String cancelReason;
    private String cancelledBy;

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    // ================= Cycle de vie =================

    public void confirm() {
        if (status != BookingStatus.PENDING)
            throw new BusinessException("Seule une réservation PENDING peut être confirmée (état actuel : " + status + ")");
        if (paymentStatus != PaymentStatus.PAID)
            throw new BusinessException("Impossible de confirmer : paiement non reçu");
        status = BookingStatus.CONFIRMED;
    }

    public void complete(LocalDateTime now) {
        if (status != BookingStatus.CONFIRMED)
            throw new BusinessException("Seule une réservation CONFIRMED peut être terminée (état actuel : " + status + ")");
        if (now.isBefore(startAt))
            throw new BusinessException("La session n'a pas encore commencé");
        status = BookingStatus.COMPLETED;
    }

    public void cancel(String by, String reason) {
        if (status != BookingStatus.PENDING && status != BookingStatus.CONFIRMED)
            throw new BusinessException("Impossible d'annuler une réservation " + status);
        status = BookingStatus.CANCELLED;
        cancelledBy = by;
        cancelReason = reason;
    }
}