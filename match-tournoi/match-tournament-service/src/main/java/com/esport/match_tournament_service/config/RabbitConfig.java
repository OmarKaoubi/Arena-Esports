package com.esport.match_tournament_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "esport.exchange";
    public static final String MATCH_FINISHED_KEY = "match.finished";
    public static final String MATCH_FINISHED_QUEUE = "match.finished.queue";

    @Bean
    public TopicExchange esportExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue matchFinishedQueue() {
        return new Queue(MATCH_FINISHED_QUEUE, true);
    }

    @Bean
    public Binding matchFinishedBinding(Queue matchFinishedQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(matchFinishedQueue).to(esportExchange).with(MATCH_FINISHED_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}