package com.esport.recruitment_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Communication SYNCHRONE Recruitment -> coaching-service (code réel de Yosr, port 8084).
 * Endpoints publics de coaching, appelés par son nom Eureka :
 *  - GET /api/coaching/offers                    : toutes les offres de coaching actives
 *  - GET /api/coaching/coaches/{coachId}/slots   : créneaux libres d'un coach
 * Coaching n'offre pas de filtre par jeu : Recruitment filtre sur gameId de son côté (PartnerService).
 */
@FeignClient(name = "coaching-service", contextId = "coachingClient")
public interface CoachingClient {

    @GetMapping("/api/coaching/offers")
    List<CoachingOfferDto> listOffers();

    @GetMapping("/api/coaching/coaches/{coachId}/slots")
    List<CoachSlotDto> freeSlots(@PathVariable("coachId") String coachId);
}
