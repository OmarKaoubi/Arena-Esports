package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.game.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
@Tag(name = "Jeux", description = "Catalogue des jeux : lecture publique, écriture réservée à l'administrateur")
public class GameController {

    private final GameService service;

    @GetMapping
    public List<GameResponse> findAll() {
        return service.findAll();
    }

    @Operation(summary = "Fiche d'un jeu, par identifiant ou par nom d'adresse (ex. valorant)")
    @GetMapping("/{idOrSlug}")
    public GameResponse findOne(@PathVariable String idOrSlug) {
        return service.findOne(idOrSlug);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameResponse create(@Valid @RequestBody GameRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public GameResponse update(@PathVariable Long id, @Valid @RequestBody GameRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @Operation(summary = "Personnages, skins, cartes, modes et équipes d'un jeu")
    @GetMapping("/{id}/items")
    public List<GameItemResponse> items(@PathVariable Long id) {
        return service.itemsOf(id);
    }

    @PostMapping("/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public GameItemResponse addItem(@PathVariable Long id, @Valid @RequestBody GameItemRequest request) {
        return service.addItem(id, request);
    }

    @PutMapping("/{id}/items/{itemId}")
    public GameItemResponse updateItem(@PathVariable Long id, @PathVariable Long itemId, @Valid @RequestBody GameItemRequest request) {
        return service.updateItem(id, itemId, request);
    }

    @DeleteMapping("/{id}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Long id, @PathVariable Long itemId) {
        service.deleteItem(id, itemId);
    }
}
