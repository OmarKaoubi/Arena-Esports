package com.esport.match_tournament_service.messaging;

import com.esport.match_tournament_service.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class MatchEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MatchEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public MatchEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** The match is already committed: a broker outage must not turn the API call into an error. */
    public void publishMatchFinished(MatchFinishedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.MATCH_FINISHED_KEY, event);
        } catch (AmqpException ex) {
            log.error("Could not publish MatchFinished for match {}: {}", event.matchId(), ex.getMessage());
        }
    }
}
