package com.esport.recruitment_service.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.esport.recruitment_service.dto.PlayerStatsResponse;
import com.esport.recruitment_service.service.PlayerStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Résultats d'un joueur, alimentés par l'événement asynchrone match.finished. */
@Tag(name = "Statistiques joueur", description = "Stats alimentées par l'événement RabbitMQ match.finished")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Donnée invalide ou tournoi d'un autre jeu"),
        @ApiResponse(responseCode = "401", description = "Jeton JWT absent ou invalide (Gateway)"),
        @ApiResponse(responseCode = "403", description = "Rôle insuffisant (Gateway) : RECRUITER requis"),
        @ApiResponse(responseCode = "404", description = "Ressource introuvable"),
        @ApiResponse(responseCode = "409", description = "Conflit : Elo insuffisant, doublon ou état incompatible"),
        @ApiResponse(responseCode = "503", description = "Microservice partenaire indisponible")
})
@RestController
@RequestMapping({"/api/stats", "/api/recruitment/stats"})   // /api/stats appartient à Tournoi dans la plateforme
@RequiredArgsConstructor
public class StatsController {

    private final PlayerStatsService statsService;

    @GetMapping("/players/{playerId}")
    public List<PlayerStatsResponse> playerStats(@PathVariable String playerId,
                                                 @RequestParam(required = false) Long gameId) {
        return statsService.find(playerId, gameId);
    }
}
