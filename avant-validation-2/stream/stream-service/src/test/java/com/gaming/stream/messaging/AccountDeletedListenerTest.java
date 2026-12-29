package com.gaming.stream.messaging;

import com.gaming.stream.service.AccountDeletionService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AccountDeletedListenerTest {

    private final AccountDeletionService accounts = mock(AccountDeletionService.class);
    private final AccountDeletedListener listener = new AccountDeletedListener(accounts, JsonMapper.builder().build());

    private void receive(String body) {
        listener.onMessage(new Message(body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void readsTheMessageOfThePlatform() {
        UUID id = UUID.randomUUID();
        receive("{\"playerId\":\"" + id + "\",\"occurredAt\":\"2026-12-29T02:15:27.928Z\"}");
        verify(accounts).accountDeleted(id);
    }

    @Test
    void anUnreadableMessageIsSetAsideInsteadOfComingBackForever() {
        for (String body : new String[]{"not json", "{}", "{\"playerId\":\"x\"}"}) {
            assertThatThrownBy(() -> receive(body)).isInstanceOf(AmqpRejectAndDontRequeueException.class);
        }
        verifyNoInteractions(accounts);
    }
}
