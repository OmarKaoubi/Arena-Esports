package com.esport.coaching.dto;

/** Secret de paiement Stripe, donné au front pour afficher le formulaire de carte. */
public record PaymentIntentResponse(String clientSecret) {}