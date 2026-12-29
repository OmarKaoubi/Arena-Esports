package com.esport.coaching.payment;

import com.esport.coaching.exception.BusinessException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Primary;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Paiement SIMULÉ : aucun appel à Stripe, aucun argent. Actif seulement si stripe.simulation=true ET sans clé Stripe
 * (dès qu'une clé est fournie, le vrai Stripe est utilisé). Mêmes cartes de test que Stripe.
 */
@Primary
@Service
@Conditional(SimulatedPaymentService.WhenAskedAndNoStripeKey.class)
public class SimulatedPaymentService extends StripePaymentService {

    /** Préfixe des paiements simulés : permet de les afficher comme tels. */
    public static final String PREFIX = "sim_";

    public SimulatedPaymentService() {
        super("", "eur");
    }

    @Override
    public PaymentIntent createPaymentIntent(BigDecimal price, Long bookingId, String playerId) {
        return intent(PREFIX + UUID.randomUUID(), "requires_payment_method");
    }

    @Override
    public PaymentIntent confirm(String paymentIntentId, String paymentMethod) {
        if (!"pm_card_visa".equals(paymentMethod)) {
            throw new BusinessException("Paiement refusé (simulation) : carte refusée");
        }
        return intent(paymentIntentId, "succeeded");
    }

    /** Un paiement simulé n'est réglé que par confirm() : ici il est toujours en attente. */
    @Override
    public PaymentIntent retrieve(String paymentIntentId) {
        return intent(paymentIntentId, "requires_payment_method");
    }

    @Override
    public Refund refund(String paymentIntentId) {
        Refund refund = new Refund();
        refund.setId(PREFIX + "re_" + UUID.randomUUID());
        refund.setStatus("succeeded");
        refund.setPaymentIntent(paymentIntentId);
        return refund;
    }

    private static PaymentIntent intent(String id, String status) {
        PaymentIntent intent = new PaymentIntent();
        intent.setId(id);
        intent.setStatus(status);
        return intent;
    }

    static class WhenAskedAndNoStripeKey implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            var env = context.getEnvironment();
            return env.getProperty("stripe.simulation", Boolean.class, false)
                    && env.getProperty("stripe.secret-key", "").isBlank();
        }
    }
}
