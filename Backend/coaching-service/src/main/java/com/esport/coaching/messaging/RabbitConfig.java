package com.esport.coaching.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Convention d'équipe :
 *  - UN seul exchange TOPIC "esport.events"
 *  - routing keys "<domaine>.<action>" : coaching.booked, payment.succeeded, match.finished...
 *  - chaque service consommateur crée SA queue "<service>.<sujet>"
 */
@Configuration
public class RabbitConfig {

    public static final String PAYMENT_QUEUE = "coaching.payment-events";

    /** Le "bureau de poste" partagé par tous les microservices. */
    @Bean
    public TopicExchange eventsExchange(@Value("${esport.events.exchange}") String name) {
        return new TopicExchange(name, true, false);
    }

    /** La "boîte aux lettres" de coaching pour les messages de paiement. */
    @Bean
    public Queue paymentEventsQueue() {
        return QueueBuilder.durable(PAYMENT_QUEUE).build();
    }

    /** Règle de tri : les messages "payment.succeeded" vont dans notre boîte. */
    @Bean
    public Binding paymentSucceededBinding(Queue paymentEventsQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(paymentEventsQueue).to(eventsExchange).with("payment.succeeded");
    }

    /** Règle de tri : les messages "payment.failed" aussi. */
    @Bean
    public Binding paymentFailedBinding(Queue paymentEventsQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(paymentEventsQueue).to(eventsExchange).with("payment.failed");
    }

    /** Les messages voyagent en JSON. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}