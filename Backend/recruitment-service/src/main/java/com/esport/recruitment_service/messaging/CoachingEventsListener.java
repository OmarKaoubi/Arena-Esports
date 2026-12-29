package com.esport.recruitment_service.messaging;

import com.esport.recruitment_service.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Communication ASYNCHRONE entrante : événements émis par coaching-service (coaching.*),
 * coaching.booked, coaching.confirmed, coaching.completed et coaching.cancelled (une réservation de coaching).
 * Le contenu n'est pas typé : Recruitment le garde tel quel dans son journal (page Communications,
 * GET /api/events), ce qui reste valable quel que soit le format choisi par le collègue.
 */
@Component
public class CoachingEventsListener {

    private static final Logger log = LoggerFactory.getLogger(CoachingEventsListener.class);

    private final EventLog eventLog;

    public CoachingEventsListener(EventLog eventLog) {
        this.eventLog = eventLog;
    }

    @RabbitListener(queues = RabbitConfig.COACHING_EVENTS_QUEUE, messageConverter = "rawMessageConverter")
    public void onCoachingEvent(Message message) {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        handle(key, body);
    }

    /** Séparé de la méthode annotée pour être testable sans RabbitMQ. */
    public void handle(String routingKey, String body) {
        log.info("[async] {} received from coaching-service -> {}", routingKey, body);
        eventLog.add("RECU (coaching-service)", routingKey, body);
    }
}
