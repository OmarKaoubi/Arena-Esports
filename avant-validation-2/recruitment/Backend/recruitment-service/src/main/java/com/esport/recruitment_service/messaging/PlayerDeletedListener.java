package com.esport.recruitment_service.messaging;

import com.esport.recruitment_service.config.RabbitConfig;
import com.esport.recruitment_service.service.AccountCleanupService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Communication ASYNCHRONE entrante : compte supprimé -> candidatures en attente retirées, offres du recruteur fermées. */
@Component
public class PlayerDeletedListener {

    private final AccountCleanupService cleanup;
    private final EventLog eventLog;

    public PlayerDeletedListener(AccountCleanupService cleanup, EventLog eventLog) {
        this.cleanup = cleanup;
        this.eventLog = eventLog;
    }

    @RabbitListener(queues = RabbitConfig.PLAYER_DELETED_QUEUE)
    public void onPlayerDeleted(PlayerDeletedEvent event) {
        eventLog.add("RECU (match-tournament-service)", RabbitConfig.PLAYER_DELETED_KEY, String.valueOf(event));
        cleanup.accountDeleted(event.playerId());
    }
}
