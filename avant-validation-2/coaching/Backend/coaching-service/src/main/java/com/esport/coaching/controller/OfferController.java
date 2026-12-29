package com.esport.coaching.controller;

import com.esport.coaching.dto.OfferRequest;
import com.esport.coaching.dto.OfferResponse;
import com.esport.coaching.security.CurrentUser;
import com.esport.coaching.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coaching/offers")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;

    // GET /api/coaching/offers → public (visiteur)
    // Filtres facultatifs, pour les autres microservices : ?coachId=... et ?gameId=...
    @GetMapping
    public List<OfferResponse> findAll(@RequestParam(required = false) String coachId,
                                       @RequestParam(required = false) Long gameId) {
        List<OfferResponse> offers = (coachId == null) ? offerService.findAllActive() : offerService.byCoach(coachId);
        return (gameId == null) ? offers : offers.stream().filter(o -> gameId.equals(o.gameId())).toList();
    }

    // GET /api/coaching/offers/5 → public (visiteur)
    @GetMapping("/{id}")
    public OfferResponse getById(@PathVariable Long id) {
        return offerService.getById(id);
    }

    // POST /api/coaching/offers → COACH uniquement
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('COACH')")
    public OfferResponse create(@Valid @RequestBody OfferRequest req) {
        return offerService.create(CurrentUser.id(), req);
    }

    // PUT /api/coaching/offers/5 → COACH uniquement (et seulement SON offre, vérifié dans le service)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COACH')")
    public OfferResponse update(@PathVariable Long id, @Valid @RequestBody OfferRequest req) {
        return offerService.update(CurrentUser.id(), id, req);
    }

    // DELETE /api/coaching/offers/5 → COACH uniquement
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('COACH')")
    public void delete(@PathVariable Long id) {
        offerService.deactivate(CurrentUser.id(), id);
    }
}