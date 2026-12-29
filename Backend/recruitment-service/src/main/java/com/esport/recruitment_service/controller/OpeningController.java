package com.esport.recruitment_service.controller;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.esport.recruitment_service.dto.OpeningRequest;
import com.esport.recruitment_service.dto.OpeningResponse;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.service.OpeningService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Offres", description = "Offres de recrutement : CRUD, fermeture, écosystème (appels Feign synchrones)")
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Donnée invalide ou tournoi d'un autre jeu"),
        @ApiResponse(responseCode = "401", description = "Jeton JWT absent ou invalide (Gateway)"),
        @ApiResponse(responseCode = "403", description = "Rôle insuffisant (Gateway) : RECRUITER requis"),
        @ApiResponse(responseCode = "404", description = "Ressource introuvable"),
        @ApiResponse(responseCode = "409", description = "Conflit : Elo insuffisant, doublon ou état incompatible"),
        @ApiResponse(responseCode = "503", description = "Microservice partenaire indisponible")
})
@RestController
@RequestMapping("/api/openings")
@RequiredArgsConstructor
public class OpeningController {

    private final OpeningService openingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OpeningResponse create(@Valid @RequestBody OpeningRequest request) {
        return openingService.create(request);
    }

    @GetMapping
    public List<OpeningResponse> findAll(@RequestParam(required = false) Long gameId,
                                         @RequestParam(required = false) OpeningStatus status,
                                         @RequestParam(required = false) Long organizationId) {
        return openingService.findAll(gameId, status, organizationId);
    }

    @GetMapping("/{id}")
    public OpeningResponse findById(@PathVariable Long id) {
        return openingService.findById(id);
    }

    /** Appelle en synchrone les autres microservices (coaching, tournoi). */
    @GetMapping("/{id}/ecosystem")
    public java.util.Map<String, Object> ecosystem(@PathVariable Long id) {
        return openingService.ecosystem(id);
    }

    @PutMapping("/{id}")
    public OpeningResponse update(@PathVariable Long id, @Valid @RequestBody OpeningRequest request) {
        return openingService.update(id, request);
    }

    @PutMapping("/{id}/close")
    public OpeningResponse close(@PathVariable Long id) {
        return openingService.close(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        openingService.delete(id);
    }
}
