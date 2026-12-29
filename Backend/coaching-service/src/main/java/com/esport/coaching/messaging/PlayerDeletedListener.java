package com.esport.coaching.messaging;

import com.esport.coaching.service.BookingService;
import com.esport.coaching.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

/** 📥 Compte supprimé : ses séances à venir sont annulées et, si c'est un coach, ses offres ne sont plus proposées. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerDeletedListener {

    public static final String QUEUE = "coaching.player-deleted";

    private final BookingService bookingService;
    private final FeedbackService feedbackService;

    @RabbitListener(queues = QUEUE)
    public void onPlayerDeleted(PlayerDeletedEvent event) {
        feedbackService.anonymize(event.playerId());
        int cancelled = bookingService.accountDeleted(event.playerId());
        log.info("📥 player.deleted reçu : compte {}, {} séance(s) à venir annulée(s)", event.playerId(), cancelled);
    }

    /** match-tournament-service publie dans son propre exchange, "esport.exchange". */
    @Configuration
    static class Messaging {
        @Bean
        Declarables playerDeletedDeclarables() {
            TopicExchange exchange = new TopicExchange("esport.exchange", true, false);
            Queue queue = new Queue(QUEUE, true);
            Binding binding = BindingBuilder.bind(queue).to(exchange).with("player.deleted");
            return new Declarables(exchange, queue, binding);
        }
    }
}
