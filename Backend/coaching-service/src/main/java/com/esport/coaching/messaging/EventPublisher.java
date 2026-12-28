package com.esport.coaching.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie les événements à RabbitMQ, mais SEULEMENT APRÈS le commit en base.
 * Si la transaction échoue (rollback), rien n'est envoyé.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${esport.events.exchange}")
    private String exchange;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOutgoing(CoachingEvents.Outgoing event) {
        try {
            rabbitTemplate.convertAndSend(exchange, event.routingKey(), event.payload());
            log.info("📣 Événement publié [{}] {}", event.routingKey(), event.payload());
        } catch (Exception e) {
            log.error("Échec de publication RabbitMQ [{}] : {}", event.routingKey(), e.getMessage());
        }
    }
}