package com.gaming.stream.messaging.config;

import org.springframework.amqp.core.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "gaming.events";

    @Bean
    TopicExchange gamingEvents() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Development only: lets you read the published events in the RabbitMQ UI. */
    @Bean
    @ConditionalOnProperty(name = "app.debug-queue", havingValue = "true")
    Declarables debugQueue(TopicExchange gamingEvents) {
        Queue queue = new Queue("stream.debug.q", true);
        return new Declarables(queue, BindingBuilder.bind(queue).to(gamingEvents).with("stream.*"));
    }
}
