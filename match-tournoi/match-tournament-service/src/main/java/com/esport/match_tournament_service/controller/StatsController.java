package com.esport.match_tournament_service.controller;

import com.esport.match_tournament_service.dto.StatsResponse;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.PlayerRatingRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final PlayerRatingRepository playerRatingRepository;

    @GetMapping
    @Transactional(readOnly = true)
    public StatsResponse stats() {
        Map<String, Long> tournaments = new LinkedHashMap<>();
        Arrays.stream(TournamentStatus.values())
                .forEach(s -> tournaments.put(s.name(), tournamentRepository.countByStatus(s)));
        Map<String, Long> matches = new LinkedHashMap<>();
        Arrays.stream(MatchStatus.values())
                .forEach(s -> matches.put(s.name(), matchRepository.countByStatus(s)));
        return new StatsResponse(tournamentRepository.count(), matchRepository.count(),
                playerRatingRepository.countPlayers(), tournaments, matches);
    }
}
