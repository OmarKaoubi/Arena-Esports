package com.esport.coaching.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 📮 Communication ASYNCHRONE recruitment → coaching.
 * Coaching crée SA propre queue, reliée à l'exchange commun "esport.events" avec la clé "offer.accepted".
 */
@Configuration
public class RecruitmentMessagingConfig {

    public static final String OFFER_ACCEPTED_QUEUE = "coaching.offer-accepted";
    public static final String OFFER_ACCEPTED_KEY = "offer.accepted";

    @Bean
    public Queue offerAcceptedQueue() {
        return new Queue(OFFER_ACCEPTED_QUEUE, true);   // durable : les messages survivent à un redémarrage
    }

    @Bean
    public Binding offerAcceptedBinding(Queue offerAcceptedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(offerAcceptedQueue).to(exchange).with(OFFER_ACCEPTED_KEY);
    }
}