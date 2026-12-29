package com.esport.match_tournament_service.messaging;

import com.esport.match_tournament_service.config.RabbitConfig;
import com.esport.match_tournament_service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/** Réservations de coaching : le coach ou le joueur concerné est prévenu. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CoachingEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitConfig.COACHING_QUEUE)
    public void onCoachingEvent(@Payload CoachingEvent event, @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String key) {
        boolean created = notificationService.coaching(key, event);
        log.info("{} réservation {} : {}", key, event.bookingId(), created ? "notification créée" : "rien à faire");
    }
}
