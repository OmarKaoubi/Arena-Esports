package com.esport.rating_service.messaging;

import com.esport.rating_service.config.RabbitConfig;
import com.esport.rating_service.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consomme MatchFinished. En cas d'échec, Spring retente (retry configuré) puis le message part
 * dans la file d'erreurs (DLQ) au lieu de bloquer la file ou d'être perdu.
 */
@Component
@RequiredArgsConstructor
public class MatchFinishedListener {

    private static final Logger log = LoggerFactory.getLogger(MatchFinishedListener.class);

    private final RatingService ratingService;

    @RabbitListener(queues = RabbitConfig.MATCH_FINISHED_QUEUE)
    public void onMatchFinished(MatchFinishedEvent event) {
        boolean applied = ratingService.apply(event);
        log.info("MatchFinished {} {}", event.matchId(), applied ? "applied" : "ignored (already processed)");
    }
}
