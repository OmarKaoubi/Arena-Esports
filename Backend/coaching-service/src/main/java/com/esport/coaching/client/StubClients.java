package com.esport.coaching.client;

import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Faux clients Profile et Payment, pour développer SEUL
 * en attendant que profile-service et payment-service soient prêts.
 * Actifs UNIQUEMENT avec le profil Spring "stub".
 */
public class StubClients {

    @Primary
    @Component
    @Profile("stub")
    static class StubProfileClient implements ProfileClient {
        @Override
        public CoachValidationResponse getCoachValidation(String coachId) {
            return new CoachValidationResponse(coachId, true);   // tous les coachs sont "validés"
        }
    }

    @Primary
    @Component
    @Profile("stub")
    static class StubPaymentClient implements PaymentClient {
        @Override
        public PaymentResponse pay(PaymentRequest request) {
            return new PaymentResponse("stub-" + UUID.randomUUID(), "SUCCEEDED");   // paiement toujours réussi
        }
    }
}