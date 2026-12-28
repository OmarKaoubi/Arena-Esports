package com.esport.coaching.client;

import java.math.BigDecimal;

/**
 * Contrat avec payment-service : POST /api/payments
 */
public record PaymentRequest(
        String referenceType,   // "COACHING"
        Long referenceId,       // l'id de la réservation
        String payerId,         // le joueur (sub Keycloak)
        String payeeId,         // le coach (sub Keycloak)
        BigDecimal amount,
        String currency
) {}