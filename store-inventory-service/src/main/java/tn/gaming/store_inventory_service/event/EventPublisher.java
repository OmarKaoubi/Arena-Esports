package tn.gaming.store_inventory_service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.gaming.store_inventory_service.config.RabbitConfig;

/**
 * Communication ASYNCHRONE : on dépose le message dans l'exchange RabbitMQ et on continue
 * sans attendre de réponse. Si RabbitMQ est indisponible, l'achat n'est pas bloqué.
 */
@Component
public class EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(InventoryEvent event) {
        String routingKey = "inventory." + event.getType().toLowerCase();   // inventory.purchase / inventory.refund
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event);
            log.info("Événement publié [{}] joueur={} objet={}", routingKey, event.getPlayerId(), event.getItemName());
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponible, événement non publié : {}", e.getMessage());
        }
    }
}
