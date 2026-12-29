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
    public static final String PLAYER_DELETED_KEY = "player.deleted";

    /** Exchange des microservices Stream et Coaching (déclaré à l'identique : topic durable). */
    public static final String STREAM_EXCHANGE = "gaming.events";
    public static final String STREAM_STARTED_KEY = "stream.started";
    public static final String STREAM_STARTED_QUEUE = "match-tournament.stream-started.queue";
    public static final String STREAM_STARTED_DLQ = "match-tournament.stream-started.dlq";
    public static final String COACHING_QUEUE = "match-tournament.coaching.queue";
    public static final String COACHING_DLQ = "match-tournament.coaching.dlq";
    public static final String RECRUITMENT_QUEUE = "match-tournament.recruitment.queue";
    public static final String RECRUITMENT_DLQ = "match-tournament.recruitment.dlq";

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

    /** Une seule file pour coaching.booked, confirmed, completed et cancelled : ils restent dans l'ordre. */
    @Bean
    public Declarables coachingDeclarables() {
        TopicExchange events = new TopicExchange(STREAM_EXCHANGE, true, false);
        Queue queue = QueueBuilder.durable(COACHING_QUEUE)
                .deadLetterExchange("").deadLetterRoutingKey(COACHING_DLQ).build();
        return new Declarables(queue, QueueBuilder.durable(COACHING_DLQ).build(),
                BindingBuilder.bind(queue).to(events).with("coaching.*"));
    }

    /** Candidature reçue ou acceptée (microservice Recrutement). */
    @Bean
    public Declarables recruitmentDeclarables() {
        TopicExchange events = new TopicExchange(STREAM_EXCHANGE, true, false);
        Queue queue = QueueBuilder.durable(RECRUITMENT_QUEUE)
                .deadLetterExchange("").deadLetterRoutingKey(RECRUITMENT_DLQ).build();
        return new Declarables(queue, QueueBuilder.durable(RECRUITMENT_DLQ).build(),
                BindingBuilder.bind(queue).to(events).with("application.submitted"),
                BindingBuilder.bind(queue).to(events).with("offer.accepted"));
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
