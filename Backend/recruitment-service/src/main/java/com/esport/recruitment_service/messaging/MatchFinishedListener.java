package com.esport.recruitment_service.messaging;

import com.esport.recruitment_service.config.RabbitConfig;
import com.esport.recruitment_service.service.PlayerStatsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Communication ASYNCHRONE entrante : reçoit match.finished et met à jour les stats locales des joueurs. */
@Component
public class MatchFinishedListener {

    private static final Logger log = LoggerFactory.getLogger(MatchFinishedListener.class);

    private final PlayerStatsService statsService;
    private final EventLog eventLog;

    public MatchFinishedListener(PlayerStatsService statsService, EventLog eventLog) {
        this.statsService = statsService;
        this.eventLog = eventLog;
    }

    @RabbitListener(queues = RabbitConfig.MATCH_FINISHED_QUEUE)
    public void onMatchFinished(MatchFinishedEvent event) {
        log.info("[async] match.finished received: match {} (game {})", event.matchId(), event.gameId());
        eventLog.add("RECU (match-tournament-service)", RabbitConfig.MATCH_FINISHED_KEY, String.valueOf(event));
        statsService.recordMatch(event);
    }
}
