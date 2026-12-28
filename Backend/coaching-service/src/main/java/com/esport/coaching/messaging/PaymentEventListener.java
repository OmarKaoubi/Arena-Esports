package com.esport.coaching.messaging;

import com.esport.coaching.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Écoute payment.succeeded / payment.failed pour mettre à jour la réservation. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventListener {

    private final BookingService bookingService;

    @RabbitListener(queues = RabbitConfig.PAYMENT_QUEUE)
    public void onPaymentEvent(PaymentEvent event) {
        if (!"COACHING".equals(event.referenceType())) return;   // ce paiement ne nous concerne pas
        log.info("👂 Paiement reçu pour la réservation {} : {}", event.referenceId(), event.status());
        bookingService.applyPaymentResult(event.referenceId(), event.paymentId(), event.status());
    }
}