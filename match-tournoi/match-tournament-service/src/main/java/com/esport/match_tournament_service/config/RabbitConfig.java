package com.esport.match_tournament_service.config;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Le producteur ne déclare que son exchange : chaque consommateur déclare sa propre file. */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "esport.exchange";
    public static final String MATCH_FINISHED_KEY = "match.finished";
    public static final String PLAYER_RENAMED_KEY = "player.renamed";

    /** Exchange du microservice Stream (déclaré à l'identique : topic durable). */
    public static final String STREAM_EXCHANGE = "gaming.events";
    public static final String STREAM_STARTED_KEY = "stream.started";
    public static final String STREAM_STARTED_QUEUE = "match-tournament.stream-started.queue";
    public static final String STREAM_STARTED_DLQ = "match-tournament.stream-started.dlq";

    @Bean
    public TopicExchange esportExchange() {
        return new TopicExchange(EXCHANGE);
    }

    /** Les messages rejetés après les retries vont dans la DLQ. */
    @Bean
    public Declarables streamStartedDeclarables() {
        TopicExchange streamEvents = new TopicExchange(STREAM_EXCHANGE, true, false);
        Queue queue = QueueBuilder.durable(STREAM_STARTED_QUEUE)
                .deadLetterExchange("").deadLetterRoutingKey(STREAM_STARTED_DLQ).build();
        return new Declarables(streamEvents, queue, QueueBuilder.durable(STREAM_STARTED_DLQ).build(),
                BindingBuilder.bind(queue).to(streamEvents).with(STREAM_STARTED_KEY));
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
