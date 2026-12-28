package com.esport.match_tournament_service;

import com.esport.match_tournament_service.outbox.OutboundPublisher;
import com.esport.match_tournament_service.outbox.OutboxEvent;
import com.esport.match_tournament_service.outbox.OutboxRelay;
import com.esport.match_tournament_service.outbox.OutboxRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Garanties de l'outbox : ordre respecté, rien de perdu si le broker est en panne. */
class OutboxRelayTest {

    private final OutboxRepository repo = Mockito.mock(OutboxRepository.class);

    private static OutboxEvent event(long id) {
        return OutboxEvent.builder().id(id).routingKey("match.finished").messageId("m" + id).payload("{\"matchId\":" + id + "}").build();
    }

    @Test
    void publishesPendingEventsInOrderAndMarksThemSent() {
        when(repo.findBySentAtIsNullOrderByIdAsc(any())).thenReturn(List.of(event(1), event(2)));
        List<String> published = new ArrayList<>();
        OutboxRelay relay = new OutboxRelay(repo, (key, id, json) -> published.add(id));

        assertEquals(2, relay.publishPending());
        assertEquals(List.of("m1", "m2"), published);
        verify(repo).markSent(eq(1L), any(LocalDateTime.class));
        verify(repo).markSent(eq(2L), any(LocalDateTime.class));
    }

    @Test
    void brokerDownKeepsEventsPendingAndStopsTheBatch() {
        when(repo.findBySentAtIsNullOrderByIdAsc(any())).thenReturn(List.of(event(1), event(2)));
        OutboundPublisher down = (key, id, json) -> {
            throw new IllegalStateException("broker down");
        };
        OutboxRelay relay = new OutboxRelay(repo, down);

        assertEquals(0, relay.publishPending());
        verify(repo, never()).markSent(any(), any());       // rien n'est marqué envoyé : il sera réessayé
    }

    @Test
    void failureOnSecondEventKeepsOrder() {
        when(repo.findBySentAtIsNullOrderByIdAsc(any())).thenReturn(List.of(event(1), event(2), event(3)));
        OutboundPublisher flaky = (key, id, json) -> {
            if (id.equals("m2")) throw new IllegalStateException("nack");
        };
        OutboxRelay relay = new OutboxRelay(repo, flaky);

        assertEquals(1, relay.publishPending());
        verify(repo).markSent(eq(1L), any(LocalDateTime.class));
        verify(repo, never()).markSent(eq(3L), any(LocalDateTime.class));   // m3 ne double pas m2
    }
}
