package com.esport.recruitment_service.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.esport.recruitment_service.dto.ApplicationRequest;
import com.esport.recruitment_service.dto.ApplicationResponse;
import com.esport.recruitment_service.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Candidatures", description = "Candidatures des joueurs : postuler, accepter, refuser, retirer")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Donnée invalide ou tournoi d'un autre jeu"),
        @ApiResponse(responseCode = "401", description = "Jeton JWT absent ou invalide (Gateway)"),
        @ApiResponse(responseCode = "403", description = "Rôle insuffisant (Gateway) : RECRUITER requis"),
        @ApiResponse(responseCode = "404", description = "Ressource introuvable"),
        @ApiResponse(responseCode = "409", description = "Conflit : Elo insuffisant, doublon ou état incompatible"),
        @ApiResponse(responseCode = "503", description = "Microservice partenaire indisponible")
})
@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@Valid @RequestBody ApplicationRequest request) {
        return applicationService.apply(request);
    }

    @GetMapping
    public List<ApplicationResponse> findAll(@RequestParam(required = false) Long openingId,
                                             @RequestParam(required = false) String playerId) {
        return applicationService.findAll(openingId, playerId);
    }

    @GetMapping("/{id}")
    public ApplicationResponse findById(@PathVariable Long id) {
        return applicationService.findById(id);
    }

    @PutMapping("/{id}/accept")
    public ApplicationResponse accept(@PathVariable Long id) {
        return applicationService.accept(id);
    }

    @PutMapping("/{id}/reject")
    public ApplicationResponse reject(@PathVariable Long id) {
        return applicationService.reject(id);
    }

    @PutMapping("/{id}/withdraw")
    public ApplicationResponse withdraw(@PathVariable Long id) {
        return applicationService.withdraw(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        applicationService.delete(id);
    }
}
