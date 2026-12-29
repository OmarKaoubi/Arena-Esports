package com.gaming.stream.messaging;

import com.gaming.stream.messaging.config.RabbitConfig;
import com.gaming.stream.service.AccountDeletionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

/** "player.deleted", published by the tournament platform. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountDeletedListener {

    private record PlayerDeleted(UUID playerId) {
    }

    private final AccountDeletionService accounts;
    private final JsonMapper json;

    @RabbitListener(queues = RabbitConfig.ACCOUNT_DELETED_QUEUE)
    public void onMessage(Message message) {
        UUID id;
        try {
            id = json.readValue(message.getBody(), PlayerDeleted.class).playerId();
        } catch (JacksonException e) {
            throw new AmqpRejectAndDontRequeueException("Unreadable player.deleted message", e);
        }
        if (id == null) {
            throw new AmqpRejectAndDontRequeueException("player.deleted without playerId");
        }
        accounts.accountDeleted(id);
        log.info("Account {} was deleted on the platform: name and publishing keys removed", id);
    }
}
