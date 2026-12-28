package com.esport.match_tournament_service.messaging;

import com.esport.match_tournament_service.config.RabbitConfig;
import com.esport.match_tournament_service.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Un joueur passe en direct : les autres participants de ses tournois sont prévenus. */
@Slf4j
@Component
@RequiredArgsConstructor
public class StreamStartedListener {

    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitConfig.STREAM_STARTED_QUEUE)
    public void onStreamStarted(StreamStartedEvent event) {
        int created = notificationService.streamStarted(event);
        log.info("StreamStarted {} : {} notification(s)", event.streamId(), created);
    }
}
