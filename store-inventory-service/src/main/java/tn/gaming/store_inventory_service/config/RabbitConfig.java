package tn.gaming.store_inventory_service.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** Exchange de type "topic" partagé par les microservices. */
    // ⬇️ MODIFIÉ (intégration) : exchange commun à toute la plateforme
    public static final String EXCHANGE = "esport.events";

    @Bean
    public TopicExchange gamingExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Les messages sont envoyés en JSON. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}