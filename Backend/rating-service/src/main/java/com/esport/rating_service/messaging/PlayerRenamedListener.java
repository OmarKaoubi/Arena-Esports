package com.esport.rating_service.messaging;

import com.esport.rating_service.config.RabbitConfig;
import com.esport.rating_service.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlayerRenamedListener {

    private static final Logger log = LoggerFactory.getLogger(PlayerRenamedListener.class);

    private final RatingService ratingService;

    @RabbitListener(queues = RabbitConfig.PLAYER_RENAMED_QUEUE)
    public void onPlayerRenamed(PlayerRenamedEvent event) {
        int rows = ratingService.rename(event.playerId(), event.displayName());
        log.info("Player {} renamed ({} rating row(s) updated)", event.playerId(), rows);
    }
}
