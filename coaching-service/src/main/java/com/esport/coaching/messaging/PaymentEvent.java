package com.esport.coaching.messaging;

/**
 * Événement REÇU de payment-service (contrat à valider avec ton coéquipier).
 * routing keys : payment.succeeded / payment.failed
 */
public record PaymentEvent(String paymentId, String referenceType, Long referenceId,
                           String status, String reason) {}