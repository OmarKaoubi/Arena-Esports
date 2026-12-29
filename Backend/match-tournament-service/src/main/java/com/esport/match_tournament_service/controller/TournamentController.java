package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.dto.MatchResponse;
import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.dto.PlayerResponse;
import com.esport.match_tournament_service.dto.TournamentRequest;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.dto.TournamentResponse;
import com.esport.match_tournament_service.service.BracketService;
import com.esport.match_tournament_service.service.PlayerService;
import com.esport.match_tournament_service.service.TournamentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;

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
    private final BracketService bracketService;
    private final PlayerService playerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TournamentResponse create(@Valid @RequestBody TournamentRequest request) {
        return tournamentService.create(request);
    }

    @GetMapping
    public PageResponse<TournamentResponse> findAll(
            @RequestParam(required = false) TournamentStatus status,
            @RequestParam(required = false) Long gameId,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 12, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return tournamentService.findAll(status, gameId, q, pageable);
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

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        tournamentService.delete(id);
    }

    // ----- inscriptions -----

    @PostMapping("/{id}/register")
    public TournamentResponse register(@PathVariable Long id) {
        playerService.ensureCurrent();
        return tournamentService.register(id);
    }

    @DeleteMapping("/{id}/register")
    public TournamentResponse unregister(@PathVariable Long id) {
        return tournamentService.unregister(id);
    }

    @GetMapping("/{id}/participants")
    public List<PlayerResponse> participants(@PathVariable Long id) {
        return tournamentService.participants(id);
    }

    @PostMapping("/{id}/participants/{playerId}")
    public TournamentResponse addParticipant(@PathVariable Long id, @PathVariable String playerId) {
        return tournamentService.addParticipant(id, playerId);
    }

    @DeleteMapping("/{id}/participants/{playerId}")
    public TournamentResponse removeParticipant(@PathVariable Long id, @PathVariable String playerId) {
        return tournamentService.removeParticipant(id, playerId);
    }

    // ----- bracket (élimination directe) -----

    @PostMapping("/{id}/bracket")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MatchResponse> generateBracket(@PathVariable Long id) {
        return bracketService.generate(id);
    }

    @PostMapping("/{id}/next-round")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MatchResponse> nextRound(@PathVariable Long id) {
        return bracketService.nextRound(id);
    }
}
