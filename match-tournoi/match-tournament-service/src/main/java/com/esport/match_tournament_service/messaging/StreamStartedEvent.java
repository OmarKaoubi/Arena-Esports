package com.esport.match_tournament_service.messaging;

/** Événement « stream.started » publié par le microservice Stream (seuls les champs utiles ici). */
public record StreamStartedEvent(String streamId, String streamerId, String title) {
}
