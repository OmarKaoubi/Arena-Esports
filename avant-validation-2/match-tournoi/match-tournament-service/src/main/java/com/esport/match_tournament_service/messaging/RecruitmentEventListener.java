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

/** Candidatures : le recruteur ou le joueur concerné est prévenu. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecruitmentEventListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitConfig.RECRUITMENT_QUEUE)
    public void onRecruitmentEvent(@Payload RecruitmentEvent event, @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String key) {
        boolean created = notificationService.recruitment(key, event);
        log.info("{} candidature {} : {}", key, event.applicationId(), created ? "notification créée" : "rien à faire");
    }
}
