package com.gaming.stream.messaging;

import com.gaming.stream.entity.OutboxEvent;
import com.gaming.stream.messaging.publisher.OutboxRelay;
import com.gaming.stream.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock OutboxEventRepository repository;
    @Mock RabbitTemplate rabbit;
    @InjectMocks OutboxRelay relay;

    private OutboxEvent pending() {
        OutboxEvent event = new OutboxEvent();
        event.setId(UUID.randomUUID());
        event.setRoutingKey("stream.started");
        event.setPayload("{}");
        when(repository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of(event));
        return event;
    }

    @Test
    void marksEventPublishedAfterConfirm() {
        OutboxEvent event = pending();

        relay.publishPending();

        verify(repository).markPublished(eq(event.getId()), any());
    }

    @Test
    void keepsEventPendingWhenRabbitIsDown() {
        pending();
        when(rabbit.invoke(any())).thenThrow(new AmqpException("down"));

        relay.publishPending();

        verify(repository, never()).markPublished(any(), any());
    }
}
