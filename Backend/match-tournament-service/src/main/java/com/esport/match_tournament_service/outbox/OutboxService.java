package com.esport.match_tournament_service.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class OutboxService {

    private final OutboxRepository repository;
    private final JsonMapper jsonMapper;

    public OutboxService(OutboxRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    /** Doit être appelé dans la transaction métier : le message n'existe que si le changement est validé. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String routingKey, String messageId, Object event) {
        repository.save(OutboxEvent.builder()
                .routingKey(routingKey)
                .messageId(messageId)
                .payload(jsonMapper.writeValueAsString(event))
                .build());
    }
}
