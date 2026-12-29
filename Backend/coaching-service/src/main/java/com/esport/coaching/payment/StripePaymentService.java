package com.esport.coaching.payment;

import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ServiceUnavailableException;
import com.stripe.exception.CardException;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;                       // ⬇️ NOUVEAU
import com.stripe.net.RequestOptions;
import com.stripe.param.PaymentIntentConfirmParams;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;           // ⬇️ NOUVEAU
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Seule classe qui parle à Stripe (mode test).
 * La clé secrète vient de la variable d'environnement STRIPE_SECRET_KEY.
 */
@Service
public class StripePaymentService {

    private static final Logger log = LoggerFactory.getLogger(StripePaymentService.class);

    private final String secretKey;
    private final String currency;

    public StripePaymentService(@Value("${stripe.secret-key:}") String secretKey,
                                @Value("${stripe.currency:eur}") String currency) {
        this.secretKey = secretKey;
        this.currency = currency;
        if (secretKey.isBlank()) {
            log.warn("⚠️ STRIPE_SECRET_KEY non définie : les paiements Stripe ne fonctionneront pas");
        }
    }

    /** 1) Crée l'intention de paiement (le montant à payer), sans encore débiter. */
    public PaymentIntent createPaymentIntent(BigDecimal price, Long bookingId, String playerId) {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(toCents(price))                 // Stripe compte en centimes : 30.00 → 3000
                .setCurrency(currency)
                .addPaymentMethodType("card")
                .setDescription("Séance de coaching - réservation #" + bookingId)
                .putMetadata("bookingId", String.valueOf(bookingId))
                .putMetadata("playerId", playerId)
                .build();
        try {
            PaymentIntent intent = PaymentIntent.create(params, options());
            log.info("Stripe : PaymentIntent {} créé pour la réservation {}", intent.getId(), bookingId);
            return intent;
        } catch (StripeException e) {
            log.error("Stripe indisponible : {}", e.getMessage());
            throw new ServiceUnavailableException("Service de paiement indisponible, réessayez plus tard");
        }
    }

    /** Récupère l'intention de paiement telle que Stripe la connaît. */
    public PaymentIntent retrieve(String paymentIntentId) {
        try {
            return PaymentIntent.retrieve(paymentIntentId, options());
        } catch (StripeException e) {
            log.error("Stripe indisponible : {}", e.getMessage());
            throw new ServiceUnavailableException("Service de paiement indisponible, réessayez plus tard");
        }
    }

    /** 2) Paie l'intention côté serveur (utilisé par Postman : "pm_card_visa"). */
    public PaymentIntent confirm(String paymentIntentId, String paymentMethod) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId, options());
            PaymentIntentConfirmParams params = PaymentIntentConfirmParams.builder()
                    .setPaymentMethod(paymentMethod)
                    .build();
            PaymentIntent confirmed = intent.confirm(params, options());
            log.info("Stripe : PaymentIntent {} → {}", confirmed.getId(), confirmed.getStatus());
            return confirmed;
        } catch (CardException e) {
            log.warn("Stripe : carte refusée ({})", e.getMessage());
            throw new BusinessException("Paiement refusé : " + e.getMessage());
        } catch (StripeException e) {
            log.error("Stripe indisponible : {}", e.getMessage());
            throw new ServiceUnavailableException("Service de paiement indisponible, réessayez plus tard");
        }
    }

    // ⬇️ NOUVEAU — 3) rembourse intégralement un paiement (annulation d'une réservation payée)
    /** Rembourse tout le montant du PaymentIntent. */
    public Refund refund(String paymentIntentId) {
        try {
            Refund refund = Refund.create(
                    RefundCreateParams.builder().setPaymentIntent(paymentIntentId).build(),
                    options());
            log.info("Stripe : remboursement {} ({}) pour {}", refund.getId(), refund.getStatus(), paymentIntentId);
            return refund;
        } catch (StripeException e) {
            log.error("Stripe : remboursement impossible : {}", e.getMessage());
            throw new ServiceUnavailableException("Remboursement impossible pour le moment, réessayez plus tard");
        }
    }

    private RequestOptions options() {
        return RequestOptions.builder().setApiKey(secretKey).build();
    }

    private long toCents(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
    }
}