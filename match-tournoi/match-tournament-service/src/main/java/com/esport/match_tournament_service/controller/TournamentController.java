package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.dto.TournamentRequest;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.dto.TournamentResponse;
import com.esport.match_tournament_service.service.TournamentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/tournaments")
@RequiredArgsConstructor
public class TournamentController {

    private final TournamentService tournamentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TournamentResponse create(@Valid @RequestBody TournamentRequest request) {
        return tournamentService.create(request);
    }

    @GetMapping
    public PageResponse<TournamentResponse> findAll(
            @RequestParam(required = false) TournamentStatus status,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 12, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return tournamentService.findAll(status, q, pageable);
    }

    @GetMapping("/{id}")
    public TournamentResponse findById(@PathVariable Long id) {
        return tournamentService.findById(id);
    }

    @PutMapping("/{id}")
    public TournamentResponse update(@PathVariable Long id, @Valid @RequestBody TournamentRequest request) {
        return tournamentService.update(id, request);
    }

    @PutMapping("/{id}/open")
    public TournamentResponse open(@PathVariable Long id) {
        return tournamentService.open(id);
    }

    @PutMapping("/{id}/finish")
    public TournamentResponse finish(@PathVariable Long id) {
        return tournamentService.finish(id);
    }

    @PutMapping("/{id}/cancel")
    public TournamentResponse cancel(@PathVariable Long id) {
        return tournamentService.cancel(id);
    }
}
