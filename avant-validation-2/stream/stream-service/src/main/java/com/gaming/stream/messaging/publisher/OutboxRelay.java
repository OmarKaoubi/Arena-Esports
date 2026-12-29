package com.gaming.stream.messaging.publisher;

import com.gaming.stream.entity.OutboxEvent;
import com.gaming.stream.messaging.config.RabbitConfig;
import com.gaming.stream.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/** Publishes pending events. Delivery is at least once. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository repository;
    private final RabbitTemplate rabbit;

    @Scheduled(fixedDelay = 1000)
    public void publishPending() {
        for (OutboxEvent event : repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                Message message = MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setMessageId(event.getId().toString())
                        .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                        .build();
                rabbit.invoke(operations -> {
                    operations.send(RabbitConfig.EXCHANGE, event.getRoutingKey(), message);
                    operations.waitForConfirmsOrDie(5000);
                    return true;
                });
                repository.markPublished(event.getId(), Instant.now());
            } catch (RuntimeException e) {
                log.warn("Event {} not published yet: {}", event.getId(), e.getMessage());
                return; // keep the order, retry on the next run
            }
        }
    }
}
