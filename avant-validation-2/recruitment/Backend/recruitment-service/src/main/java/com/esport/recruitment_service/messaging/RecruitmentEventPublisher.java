package com.esport.recruitment_service.messaging;

import com.esport.recruitment_service.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Publie les événements de Recruitment sur l'exchange commun (communication asynchrone). */
@Component
public class RecruitmentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RecruitmentEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final EventLog eventLog;
    private final String exchange;

    public RecruitmentEventPublisher(RabbitTemplate rabbitTemplate, EventLog eventLog,
                                     TopicExchange esportExchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.eventLog = eventLog;
        this.exchange = esportExchange.getName();
    }

    /** Publie après le commit de la transaction en cours (ou tout de suite s'il n'y en a pas). */
    public void publishAfterCommit(String routingKey, Object event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish(routingKey, event);
                }
            });
        } else {
            publish(routingKey, event);
        }
    }

    public void publish(String routingKey, Object event) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event);
            eventLog.add("PUBLIE", routingKey, String.valueOf(event));
        } catch (Exception ex) {
            // RabbitMQ indisponible : l'opération métier reste valide, on trace seulement l'erreur
            log.warn("Could not publish event '{}': {}", routingKey, ex.getMessage());
        }
    }
}
