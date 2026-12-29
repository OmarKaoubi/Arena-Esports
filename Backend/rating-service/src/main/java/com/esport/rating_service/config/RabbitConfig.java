package com.esport.rating_service.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "esport.exchange";
    public static final String DEAD_LETTER_EXCHANGE = "esport.dlx";
    public static final String MATCH_FINISHED_KEY = "match.finished";
    public static final String MATCH_FINISHED_QUEUE = "rating.match-finished.queue";
    public static final String MATCH_FINISHED_DLQ = "rating.match-finished.dlq";
    public static final String PLAYER_RENAMED_KEY = "player.renamed";
    public static final String PLAYER_RENAMED_QUEUE = "rating.player-renamed.queue";
    public static final String PLAYER_RENAMED_DLQ = "rating.player-renamed.dlq";

    @Bean
    TopicExchange esportExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    /** File propre à ce service : les messages rejetés après les retries vont dans la DLQ. */
    @Bean
    Queue matchFinishedQueue() {
        return QueueBuilder.durable(MATCH_FINISHED_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(MATCH_FINISHED_DLQ)
                .build();
    }

    @Bean
    Queue matchFinishedDeadLetterQueue() {
        return QueueBuilder.durable(MATCH_FINISHED_DLQ).build();
    }

    @Bean
    Queue playerRenamedQueue() {
        return QueueBuilder.durable(PLAYER_RENAMED_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(PLAYER_RENAMED_DLQ)
                .build();
    }

    @Bean
    Queue playerRenamedDeadLetterQueue() {
        return QueueBuilder.durable(PLAYER_RENAMED_DLQ).build();
    }

    @Bean
    Binding playerRenamedBinding(Queue playerRenamedQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(playerRenamedQueue).to(esportExchange).with(PLAYER_RENAMED_KEY);
    }

    @Bean
    Binding playerRenamedDeadLetterBinding(Queue playerRenamedDeadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(playerRenamedDeadLetterQueue).to(deadLetterExchange).with(PLAYER_RENAMED_DLQ);
    }

    @Bean
    Binding matchFinishedBinding(Queue matchFinishedQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(matchFinishedQueue).to(esportExchange).with(MATCH_FINISHED_KEY);
    }

    @Bean
    Binding deadLetterBinding(Queue matchFinishedDeadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(matchFinishedDeadLetterQueue).to(deadLetterExchange).with(MATCH_FINISHED_DLQ);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
