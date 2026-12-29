package com.esport.recruitment_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.support.converter.SimpleMessageConverter;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RepublishMessageRecoverer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Communication ASYNCHRONE (RabbitMQ) : un seul exchange partagé par toute la plateforme.
 * Recruitment PUBLIE : opening.published, opening.closed, application.submitted, offer.accepted.
 * Recruitment CONSOMME :
 *  - match.finished  (match-tournament-service) -> statistiques des joueurs
 *  - player.deleted  (match-tournament-service) -> candidatures en attente retirées, offres du recruteur fermées
 *  - coaching.*      (coaching-service : coaching.booked, .confirmed, .completed, .cancelled) -> journal des événements
 * Chaque microservice intéressé déclare sa propre file et la lie à l'exchange.
 */
@Configuration
public class RabbitConfig {

    /** Exchange commun de l'équipe (coaching, wallet, store-inventory) : Recruitment y publie et y écoute coaching.*. */
    public static final String EXCHANGE = "esport.events";   // valeur par défaut de esport.events.exchange
    /** Exchange utilisé par match-tournament-service (son code publie match.finished ici) : Recruitment l'écoute en plus. */
    public static final String TOURNAMENT_EXCHANGE = "esport.exchange";

    // routing keys publiées par Recruitment
    public static final String OPENING_PUBLISHED_KEY = "opening.published";
    public static final String OPENING_CLOSED_KEY = "opening.closed";
    public static final String APPLICATION_SUBMITTED_KEY = "application.submitted";
    public static final String OFFER_ACCEPTED_KEY = "offer.accepted";

    // routing key consommée
    public static final String MATCH_FINISHED_KEY = "match.finished";
    public static final String PLAYER_DELETED_KEY = "player.deleted";

    // files de Recruitment
    public static final String MATCH_FINISHED_QUEUE = "recruitment.match-finished.queue";
    public static final String PLAYER_DELETED_QUEUE = "recruitment.player-deleted.queue";
    public static final String AUDIT_QUEUE = "recruitment.events.audit.queue";
    public static final String COACHING_EVENTS_QUEUE = "recruitment.coaching-events.queue";
    public static final String DEAD_LETTER_QUEUE = "recruitment.dlq";

    @Bean
    public TopicExchange esportExchange(@Value("${esport.events.exchange:" + EXCHANGE + "}") String name) {
        return new TopicExchange(name);
    }

    @Bean
    public TopicExchange tournamentExchange() {
        return new TopicExchange(TOURNAMENT_EXCHANGE);
    }

    @Bean
    public Queue matchFinishedQueue() {
        return new Queue(MATCH_FINISHED_QUEUE, true);
    }

    @Bean
    public Binding matchFinishedBinding(Queue matchFinishedQueue, TopicExchange tournamentExchange) {
        return BindingBuilder.bind(matchFinishedQueue).to(tournamentExchange).with(MATCH_FINISHED_KEY);
    }

    @Bean
    public Queue playerDeletedQueue() {
        return new Queue(PLAYER_DELETED_QUEUE, true);
    }

    @Bean
    public Binding playerDeletedBinding(Queue playerDeletedQueue, TopicExchange tournamentExchange) {
        return BindingBuilder.bind(playerDeletedQueue).to(tournamentExchange).with(PLAYER_DELETED_KEY);
    }

    /** File de démonstration : reçoit tout ce que Recruitment publie, visible dans la console RabbitMQ. */
    @Bean
    public Queue auditQueue() {
        return new Queue(AUDIT_QUEUE, true);
    }

    @Bean
    public Binding auditOpeningBinding(Queue auditQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(auditQueue).to(esportExchange).with("opening.*");
    }

    @Bean
    public Binding auditApplicationBinding(Queue auditQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(auditQueue).to(esportExchange).with("application.*");
    }

    @Bean
    public Binding auditOfferBinding(Queue auditQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(auditQueue).to(esportExchange).with("offer.*");
    }

    /** Événements émis par coaching-service (coaching.*). */
    @Bean
    public Queue coachingEventsQueue() {
        return new Queue(COACHING_EVENTS_QUEUE, true);
    }

    @Bean
    public Binding coachingEventsBinding(Queue coachingEventsQueue, TopicExchange esportExchange) {
        return BindingBuilder.bind(coachingEventsQueue).to(esportExchange).with("coaching.*");
    }

    /** Après les essais (profil platform), un message en erreur est rangé dans cette file au lieu d'être perdu. */
    @Bean
    public Queue deadLetterQueue() {
        return new Queue(DEAD_LETTER_QUEUE, true);
    }

    @Bean
    public MessageRecoverer messageRecoverer(RabbitTemplate rabbitTemplate) {
        return new RepublishMessageRecoverer(rabbitTemplate, "", DEAD_LETTER_QUEUE);
    }

    /**
     * Pour les files du journal, lues telles quelles : le convertisseur JSON chercherait la classe Java de l'émetteur,
     * absente ici, et tous les messages seraient rejetés.
     */
    @Bean
    public MessageConverter rawMessageConverter() {
        return new SimpleMessageConverter();
    }

    @Bean
    @Primary
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
