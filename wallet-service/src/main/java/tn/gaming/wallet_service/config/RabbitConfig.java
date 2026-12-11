package tn.gaming.wallet_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // ⬇️ MODIFIÉ (intégration) : exchange commun à toute la plateforme
    public static final String EXCHANGE = "esport.events";
    public static final String QUEUE = "wallet.transactions";

    @Bean
    public TopicExchange gamingExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** File durable : les messages sont gardés même si wallet-service est arrêté. */
    @Bean
    public Queue walletTransactionsQueue() {
        return new Queue(QUEUE, true);
    }

    /** Tous les événements "inventory.*" (purchase, refund) arrivent dans la file. */
    @Bean
    public Binding inventoryBinding(Queue walletTransactionsQueue, TopicExchange gamingExchange) {
        return BindingBuilder.bind(walletTransactionsQueue).to(gamingExchange).with("inventory.#");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        // la classe Java de l'émetteur n'existe pas ici : on convertit vers le type du paramètre du listener
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}