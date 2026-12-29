package com.esport.recruitment_service.messaging;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/** Journal en mémoire des 100 derniers événements asynchrones (publiés / reçus), affiché dans le frontend. */
@Component
public class EventLog {

    public record Entry(Instant at, String direction, String routingKey, String payload) {
    }

    private static final int MAX = 100;

    private final ConcurrentLinkedDeque<Entry> entries = new ConcurrentLinkedDeque<>();

    public void add(String direction, String routingKey, String payload) {
        entries.addFirst(new Entry(Instant.now(), direction, routingKey, payload));
        while (entries.size() > MAX) {
            entries.pollLast();
        }
    }

    /** Du plus récent au plus ancien. */
    public List<Entry> recent() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
