package com.esport.recruitment_service.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.esport.recruitment_service.messaging.EventLog;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Affiche les derniers événements RabbitMQ publiés et reçus par Recruitment (démonstration). */
@Tag(name = "Événements asynchrones", description = "Journal des événements RabbitMQ publiés et reçus")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Donnée invalide ou tournoi d'un autre jeu"),
        @ApiResponse(responseCode = "401", description = "Jeton JWT absent ou invalide (Gateway)"),
        @ApiResponse(responseCode = "403", description = "Rôle insuffisant (Gateway) : RECRUITER requis"),
        @ApiResponse(responseCode = "404", description = "Ressource introuvable"),
        @ApiResponse(responseCode = "409", description = "Conflit : Elo insuffisant, doublon ou état incompatible"),
        @ApiResponse(responseCode = "503", description = "Microservice partenaire indisponible")
})
@RestController
@RequestMapping({"/api/events", "/api/recruitment/events"})
@RequiredArgsConstructor
public class EventsController {

    private final EventLog eventLog;

    @GetMapping
    public List<EventLog.Entry> recent() {
        return eventLog.recent();
    }
}
