package com.esport.match_tournament_service.service;

import com.esport.match_tournament_service.client.RatingClient;
import com.esport.match_tournament_service.dto.MatchResponse;
import com.esport.match_tournament_service.entity.Match;
import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.entity.TournamentRegistration;
import com.esport.match_tournament_service.enums.MatchStatus;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.exception.ResourceNotFoundException;
import com.esport.match_tournament_service.repository.MatchRepository;
import com.esport.match_tournament_service.repository.TournamentRegistrationRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Élimination directe : round 1 tiré par seed (ELO), puis un tour par appel avec les vainqueurs. */
@Service
@RequiredArgsConstructor
public class BracketService {

    private final TournamentRepository tournamentRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final RatingClient ratingClient;
    private final MatchRepository matchRepository;
    private final MatchService matchService;

    @Transactional
    public List<MatchResponse> generate(Long tournamentId) {
        Tournament t = lock(tournamentId);
        if (t.getStatus() != TournamentStatus.OPEN) {
            throw new IllegalStateException("Le bracket ne peut être généré que si les inscriptions sont ouvertes");
        }
        if (matchRepository.existsByTournamentId(tournamentId)) {
            throw new IllegalStateException("Ce tournoi a déjà des matchs");
        }
        List<String> players = new ArrayList<>(registrationRepository
                .findByTournamentIdOrderByRegisteredAtAscIdAsc(tournamentId).stream()
                .map(TournamentRegistration::getPlayerId).toList());
        int n = players.size();
        if (n < 2 || Integer.bitCount(n) != 1) {
            throw new IllegalStateException("Le nombre d'inscrits doit être 2, 4, 8, 16… (actuellement " + n + ")");
        }

        // ELO fourni par rating-service ; s'il est indisponible, tout le monde vaut 1000 (ordre alphabétique)
        Map<String, Integer> elo = ratingClient.elos(t.getGameId(), players);
        players.sort(Comparator.comparing((String p) -> elo.getOrDefault(p, RatingClient.DEFAULT_ELO)).reversed()
                .thenComparing(p -> p));

        List<Integer> order = seedOrder(n);
        List<Match> created = new ArrayList<>();
        for (int i = 0; i < n; i += 2) {
            created.add(matchRepository.save(Match.builder().tournament(t).gameId(t.getGameId())
                    .firstPlayerId(players.get(order.get(i) - 1))
                    .secondPlayerId(players.get(order.get(i + 1) - 1))
                    .round(1).build()));
        }
        return matchService.toResponses(created);
    }

    @Transactional
    public List<MatchResponse> nextRound(Long tournamentId) {
        Tournament t = lock(tournamentId);
        if (t.getStatus() != TournamentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Le tour suivant n'est possible que si le tournoi est en cours");
        }
        List<Match> all = matchRepository.findByTournamentIdOrderByIdAsc(tournamentId);
        int last = all.stream().map(Match::getRound).filter(r -> r != null).max(Integer::compare)
                .orElseThrow(() -> new IllegalStateException("Aucun tour à poursuivre"));
        // Un match annulé garde sa place dans le bracket : le match manuel qui le remplace (mêmes joueurs, même tour) la reprend.
        Map<Set<String>, Match> pairs = new LinkedHashMap<>();
        all.stream().filter(m -> m.getRound() != null && m.getRound() == last)
                .forEach(m -> pairs.merge(Set.of(m.getFirstPlayerId(), m.getSecondPlayerId()), m,
                        (old, replay) -> old.getStatus() == MatchStatus.CANCELLED ? replay : old));
        for (Match m : pairs.values()) {
            if (m.getStatus() == MatchStatus.CANCELLED) {
                throw new IllegalStateException("Le match #" + m.getId() + " du tour " + last
                        + " a été annulé : ajoute un match entre les deux mêmes joueurs au tour " + last + " pour le remplacer");
            }
            if (m.getStatus() != MatchStatus.FINISHED) {
                throw new IllegalStateException("Tous les matchs du tour " + last + " doivent d'abord être terminés");
            }
        }
        List<String> winners = pairs.values().stream().map(Match::getWinnerId).toList();
        if (winners.size() == 1) {
            throw new IllegalStateException("La finale est jouée : clôture le tournoi");
        }
        if (winners.size() % 2 != 0) {
            throw new IllegalStateException("Impossible d'apparier un nombre impair de vainqueurs");
        }
        List<Match> created = new ArrayList<>();
        for (int i = 0; i < winners.size(); i += 2) {
            created.add(matchRepository.save(Match.builder().tournament(t).gameId(t.getGameId())
                    .firstPlayerId(winners.get(i)).secondPlayerId(winners.get(i + 1))
                    .round(last + 1).build()));
        }
        return matchService.toResponses(created);
    }

    /** Ordre standard des seeds : pour 8 -> 1,8,4,5,2,7,3,6 (le seed 1 ne croise le 2 qu'en finale). */
    static List<Integer> seedOrder(int n) {
        List<Integer> order = new ArrayList<>(List.of(1, 2));
        while (order.size() < n) {
            int m = order.size() * 2;
            List<Integer> next = new ArrayList<>();
            for (int s : order) {
                next.add(s);
                next.add(m + 1 - s);
            }
            order = next;
        }
        return order;
    }

    private Tournament lock(Long id) {
        return tournamentRepository.lockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi " + id + " introuvable"));
    }
}
