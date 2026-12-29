package com.esport.match_tournament_service.outbox;

import com.esport.match_tournament_service.config.RabbitConfig;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class RabbitOutboundPublisher implements OutboundPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitOutboundPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Attend la confirmation (publisher confirm) du broker avant de considérer le message comme envoyé. */
    @Override
    public void publish(String routingKey, String messageId, String jsonPayload) {
        Message message = MessageBuilder.withBody(jsonPayload.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding("UTF-8")
                .setMessageId(messageId)
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        rabbitTemplate.invoke(ops -> {
            ops.send(RabbitConfig.EXCHANGE, routingKey, message);
            ops.waitForConfirmsOrDie(5000);
            return null;
        });
    }
}
