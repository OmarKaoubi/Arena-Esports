package com.esport.recruitment_service.messaging;

import com.esport.recruitment_service.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RecruitmentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RecruitmentEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public RecruitmentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishOfferAccepted(OfferAcceptedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.OFFER_ACCEPTED_KEY, event);
        } catch (Exception ex) {
            // RabbitMQ indisponible : l'acceptation reste valide, on trace seulement l'erreur
            log.warn("Could not publish OfferAccepted event for application {}: {}",
                    event.applicationId(), ex.getMessage());
        }
    }
}
