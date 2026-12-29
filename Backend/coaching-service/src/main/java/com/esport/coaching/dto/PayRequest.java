package com.esport.coaching.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Moyen de paiement Stripe.
 * En mode test : "pm_card_visa" (accepté) ou "pm_card_chargeDeclined" (refusé).
 */
public record PayRequest(
        @NotBlank(message = "Le moyen de paiement est obligatoire")
        String paymentMethod
) {
}