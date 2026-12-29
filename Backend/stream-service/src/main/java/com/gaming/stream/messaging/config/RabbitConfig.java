package com.gaming.stream.messaging.config;

import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "gaming.events";

    /** Exchange of the tournament platform. */
    public static final String PLATFORM_EXCHANGE = "esport.exchange";
    public static final String ACCOUNT_DELETED_QUEUE = "stream.account-deleted.q";
    public static final String ACCOUNT_DELETED_DLQ = "stream.account-deleted.dlq";

    @Bean
    TopicExchange gamingEvents() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Declarables accountDeletedQueue() {
        TopicExchange platform = new TopicExchange(PLATFORM_EXCHANGE, true, false);
        Queue queue = QueueBuilder.durable(ACCOUNT_DELETED_QUEUE)
                .deadLetterExchange("").deadLetterRoutingKey(ACCOUNT_DELETED_DLQ).build();
        return new Declarables(platform, queue, new Queue(ACCOUNT_DELETED_DLQ, true),
                BindingBuilder.bind(queue).to(platform).with("player.deleted"));
    }

    /** Development only: lets you read the published events in the RabbitMQ UI. */
    @Bean
    @ConditionalOnProperty(name = "app.debug-queue", havingValue = "true")
    Declarables debugQueue(TopicExchange gamingEvents) {
        Queue queue = new Queue("stream.debug.q", true);
        return new Declarables(queue, BindingBuilder.bind(queue).to(gamingEvents).with("stream.*"));
    }
}
