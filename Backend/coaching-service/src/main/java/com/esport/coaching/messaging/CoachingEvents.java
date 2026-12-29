package com.esport.coaching.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Les événements PUBLIÉS par coaching-service.
 * C'est un CONTRAT : les services abonnés lisent les mêmes champs.
 */
public final class CoachingEvents {

    private CoachingEvents() {}

    // Les routing keys ("adresses" sur l'enveloppe)
    public static final String BOOKED    = "coaching.booked";
    public static final String CONFIRMED = "coaching.confirmed";
    public static final String COMPLETED = "coaching.completed";
    public static final String CANCELLED = "coaching.cancelled";

    // ⬇️ NOUVEAU (A2) : clé écoutée PAR LE WALLET d'Arij (binding "inventory.#" de sa file wallet.transactions)
    public static final String WALLET_HISTORY = "inventory.coaching-completed";

    /** Un joueur a réservé → notification prévient le coach. */
    public record CoachingBooked(Long bookingId, String coachId, String playerId, Long offerId,
                                 String offerTitle, LocalDateTime startAt, BigDecimal price,
                                 Instant occurredAt) {}

    /** Le coach a confirmé → notification prévient le joueur. */
    public record CoachingConfirmed(Long bookingId, String coachId, String playerId,
                                    LocalDateTime startAt, Instant occurredAt) {}

    /** Session terminée. playerNumber = numéro du joueur (Long) compris par les autres services. */
    public record CoachingCompleted(Long bookingId, String coachId, String playerId,
                                    Long playerNumber,
                                    Long gameId, Integer durationMinutes, Instant occurredAt) {}

    /** Annulation → payment peut rembourser, notification prévient l'autre partie. */
    public record CoachingCancelled(Long bookingId, String coachId, String playerId, String cancelledBy,
                                    String reason, String paymentId, Instant occurredAt) {}

    /**
     * ⬇️ NOUVEAU (A2) : message au FORMAT DU WALLET (mêmes champs que InventoryEvent d'Arij).
     * Le wallet l'enregistre dans l'historique du joueur, sans aucune modification de son code.
     *   type        : "COACHING_COMPLETED"
     *   playerId    : le même que dans le wallet (numéro du joueur, ou identifiant Keycloak)
     *   storeItemId : on y met le numéro de la réservation (référence)
     *   itemName    : description lisible
     *   amount      : valeur de la séance en coins (10 coins par euro)
     *   occurredAt  : date locale au format "2026-12-28T17:30:00" (lue avec LocalDateTime.parse côté wallet)
     */
    public record WalletHistoryEvent(String type, String playerId, Long storeItemId,
                                     String itemName, int amount, String occurredAt) {}

    /** Enveloppe interne : routing key + contenu du message. */
    public record Outgoing(String routingKey, Object payload) {}
}