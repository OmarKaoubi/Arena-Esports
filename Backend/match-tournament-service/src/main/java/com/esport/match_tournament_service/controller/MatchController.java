package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.dto.FinishMatchRequest;
import com.esport.match_tournament_service.dto.MatchRequest;
import com.esport.match_tournament_service.dto.MatchResponse;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.service.MatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatchResponse create(@Valid @RequestBody MatchRequest request) {
        return matchService.create(request);
    }

    @GetMapping
    public PageResponse<MatchResponse> findAll(
            @RequestParam(required = false) Long tournamentId,
            @RequestParam(required = false) MatchStatus status,
            @RequestParam(required = false) String playerId,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return matchService.findAll(tournamentId, status, playerId, pageable);
    }

    @GetMapping("/{id}")
    public MatchResponse findById(@PathVariable Long id) {
        return matchService.findById(id);
    }

    @PutMapping("/{id}/start")
    public MatchResponse start(@PathVariable Long id) {
        return matchService.start(id);
    }

    @PutMapping("/{id}/finish")
    public MatchResponse finish(@PathVariable Long id, @Valid @RequestBody FinishMatchRequest request) {
        return matchService.finish(id, request);
    }

    @PutMapping("/{id}/cancel")
    public MatchResponse cancel(@PathVariable Long id) {
        return matchService.cancel(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        matchService.delete(id);
    }
}
