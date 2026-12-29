package com.esport.coaching.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;

/** Envoie l'e-mail de confirmation APRÈS le commit (même principe que nos événements RabbitMQ). */
@Component
@RequiredArgsConstructor
public class PaymentNotificationListener {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
    private final EmailService email;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentConfirmed(PaymentConfirmedEvent e) {
        String subject = "✅ Paiement confirmé — réservation n°" + e.bookingId();
        String text = """
                Bonjour %s,

                Votre paiement de %s € a bien été reçu.

                Séance : %s
                Date   : %s
                Réservation n°%d

                Votre coach doit maintenant confirmer la séance.
                Bon coaching !

                — Arena Esports
                """.formatted(e.playerName(), e.price(), e.offerTitle(), e.startAt().format(FMT), e.bookingId());
        email.send(e.email(), subject, text);
    }
}