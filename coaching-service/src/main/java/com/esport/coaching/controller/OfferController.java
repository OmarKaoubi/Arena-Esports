package com.esport.coaching.controller;

import com.esport.coaching.dto.OfferRequest;
import com.esport.coaching.dto.OfferResponse;
import com.esport.coaching.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coaching/offers")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;

    // GET /api/coaching/offers  → liste des offres actives
    @GetMapping
    public List<OfferResponse> findAll() {
        return offerService.findAllActive();
    }

    // GET /api/coaching/offers/5  → détail d'une offre
    @GetMapping("/{id}")
    public OfferResponse getById(@PathVariable Long id) {
        return offerService.getById(id);
    }

    // POST /api/coaching/offers  → créer une offre
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferResponse create(@RequestHeader("X-User-Id") String coachId,
                                @Valid @RequestBody OfferRequest req) {
        return offerService.create(coachId, req);
    }

    // PUT /api/coaching/offers/5  → modifier une offre
    @PutMapping("/{id}")
    public OfferResponse update(@RequestHeader("X-User-Id") String coachId,
                                @PathVariable Long id,
                                @Valid @RequestBody OfferRequest req) {
        return offerService.update(coachId, id, req);
    }

    // DELETE /api/coaching/offers/5  → désactiver une offre
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader("X-User-Id") String coachId,
                       @PathVariable Long id) {
        offerService.deactivate(coachId, id);
    }
}