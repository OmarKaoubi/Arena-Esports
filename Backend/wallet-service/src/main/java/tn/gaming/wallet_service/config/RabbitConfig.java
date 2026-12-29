package tn.gaming.wallet_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "gaming.events";
    public static final String QUEUE = "wallet.transactions";

    /** Exchange de Match & Tournoi (déclaré à l'identique : topic durable). */
    public static final String MATCH_EXCHANGE = "esport.exchange";
    public static final String MATCH_QUEUE = "wallet.match-finished";
    public static final String DLQ = "wallet.dlq";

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

    /** Fin d'un match : le vainqueur gagne des coins. */
    @Bean
    public Declarables matchDeclarables() {
        TopicExchange matches = new TopicExchange(MATCH_EXCHANGE, true, false);
        Queue queue = new Queue(MATCH_QUEUE, true);
        return new Declarables(matches, queue, new Queue(DLQ, true),
                BindingBuilder.bind(queue).to(matches).with("match.finished"));
    }

    /** Après 3 échecs, le message est rangé dans wallet.dlq avec l'erreur, au lieu d'être perdu ou relu sans fin. */
    @Bean
    public MessageRecoverer messageRecoverer(RabbitTemplate rabbitTemplate) {
        return new RepublishMessageRecoverer(rabbitTemplate, "", DLQ);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        // la classe Java de l'émetteur n'existe pas ici : on convertit vers le type du paramètre du listener
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
