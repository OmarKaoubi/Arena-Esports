package com.esport.match_tournament_service.outbox;

/** Envoi d'un message vers le broker ; lève une exception si le broker ne confirme pas. */
public interface OutboundPublisher {
    void publish(String routingKey, String messageId, String jsonPayload);
}
