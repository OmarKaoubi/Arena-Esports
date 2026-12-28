package com.esport.coaching.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Les événements PUBLIÉS par coaching-service.
 * C'est un CONTRAT : les services abonnés (wallet, notification, engagement...) lisent les mêmes champs.
 */
public final class CoachingEvents {

    private CoachingEvents() {}

    // Les routing keys ("adresses" sur l'enveloppe)
    public static final String BOOKED    = "coaching.booked";
    public static final String CONFIRMED = "coaching.confirmed";
    public static final String COMPLETED = "coaching.completed";
    public static final String CANCELLED = "coaching.cancelled";

    /** Un joueur a réservé → notification prévient le coach. */
    public record CoachingBooked(Long bookingId, String coachId, String playerId, Long offerId,
                                 String offerTitle, LocalDateTime startAt, BigDecimal price,
                                 Instant occurredAt) {}

    /** Le coach a confirmé → notification prévient le joueur. */
    public record CoachingConfirmed(Long bookingId, String coachId, String playerId,
                                    LocalDateTime startAt, Instant occurredAt) {}

    /**
     * Session terminée → wallet crédite des coins de récompense au joueur (A2).
     * ⬇️ NOUVEAU : playerNumber = numéro du joueur (Long) compris par wallet-service,
     *    alors que playerId est l'identifiant Keycloak (UUID texte).
     */
    public record CoachingCompleted(Long bookingId, String coachId, String playerId,
                                    Long playerNumber,                                  // ⬇️ NOUVEAU
                                    Long gameId, Integer durationMinutes, Instant occurredAt) {}

    /** Annulation → payment peut rembourser, notification prévient l'autre partie. */
    public record CoachingCancelled(Long bookingId, String coachId, String playerId, String cancelledBy,
                                    String reason, String paymentId, Instant occurredAt) {}

    /** Enveloppe interne : routing key + contenu du message. */
    public record Outgoing(String routingKey, Object payload) {}
}