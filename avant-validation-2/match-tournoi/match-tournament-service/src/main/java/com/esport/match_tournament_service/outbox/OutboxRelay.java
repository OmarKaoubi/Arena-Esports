package com.esport.match_tournament_service.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Relais : publie les messages non envoyés, dans l'ordre. Si le broker est en panne, les messages restent
 * en base et partent dès son retour : aucun événement n'est perdu (livraison « au moins une fois »).
 */
@Component
@ConditionalOnProperty(name = "app.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final int BATCH_SIZE = 50;

    private final OutboxRepository repository;
    private final OutboundPublisher publisher;

    public OutboxRelay(OutboxRepository repository, OutboundPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:2000}")
    public void relay() {
        publishPending();
    }

    /** @return nombre de messages publiés pendant ce passage */
    public int publishPending() {
        List<OutboxEvent> pending = repository.findBySentAtIsNullOrderByIdAsc(PageRequest.of(0, BATCH_SIZE));
        int sent = 0;
        for (OutboxEvent event : pending) {
            try {
                publisher.publish(event.getRoutingKey(), event.getMessageId(), event.getPayload());
            } catch (Exception ex) {
                log.warn("Outbox: broker injoignable ({}), {} message(s) restent en attente", ex.getMessage(), pending.size() - sent);
                return sent;                       // on garde l'ordre : on réessaie au prochain passage
            }
            repository.markSent(event.getId(), LocalDateTime.now());
            sent++;
        }
        return sent;
    }

    /** Purge quotidienne des messages envoyés depuis plus de 7 jours. */
    @Scheduled(cron = "0 15 3 * * *")
    public void purge() {
        int n = repository.deleteSentBefore(LocalDateTime.now().minusDays(7));
        if (n > 0) log.info("Outbox: {} message(s) envoyés purgés", n);
    }
}
