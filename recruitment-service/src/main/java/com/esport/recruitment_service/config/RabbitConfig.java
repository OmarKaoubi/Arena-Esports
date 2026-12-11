package com.esport.recruitment_service.config;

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

    // ⬇️ MODIFIÉ (intégration) : exchange commun à toute la plateforme
    public static final String EXCHANGE = "esport.events";
    public static final String OFFER_ACCEPTED_KEY = "offer.accepted";
    public static final String OFFER_ACCEPTED_QUEUE = "offer.accepted.queue";

    @Bean
    public TopicExchange esportExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue offerAcceptedQueue() {
        return new Queue(OFFER_ACCEPTED_QUEUE, true);
    }

    @Bean
    public Binding offerAcceptedBinding(Queue offerAcceptedQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(offerAcceptedQueue).to(esportExchange).with(OFFER_ACCEPTED_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}