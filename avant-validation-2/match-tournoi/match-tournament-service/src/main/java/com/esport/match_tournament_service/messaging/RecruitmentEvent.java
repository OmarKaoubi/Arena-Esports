package com.esport.match_tournament_service.messaging;

/** Champs utiles ici de « application.submitted » et « offer.accepted » (microservice Recrutement) ; recruiterId : le premier seulement. */
public record RecruitmentEvent(Long applicationId, String playerId, String recruiterId, String openingTitle) {
}
