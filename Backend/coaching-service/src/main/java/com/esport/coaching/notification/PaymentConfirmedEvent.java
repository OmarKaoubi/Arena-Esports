package com.esport.coaching.notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Événement interne : une réservation vient d'être payée (déclenche l'e-mail au joueur). */
public record PaymentConfirmedEvent(Long bookingId, String email, String playerName,
                                    String offerTitle, BigDecimal price, LocalDateTime startAt) {}