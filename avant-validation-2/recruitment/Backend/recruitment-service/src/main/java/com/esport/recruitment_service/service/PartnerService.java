package com.esport.recruitment_service.service;

import com.esport.recruitment_service.client.CoachingClient;
import com.esport.recruitment_service.client.CoachingOfferDto;
import com.esport.recruitment_service.client.MatchTournamentClient;
import com.esport.recruitment_service.client.PlayerRatingDto;
import com.esport.recruitment_service.client.RatingClient;
import com.esport.recruitment_service.client.TournamentDto;
import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.exception.ResourceNotFoundException;
import com.esport.recruitment_service.exception.ServiceUnavailableException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Point unique de la communication SYNCHRONE (OpenFeign) de Recruitment
 * avec les DEUX microservices partenaires choisis :
 *  - match-tournament-service : validation du tournoi d'une offre, Elo d'un joueur (règles métier, bloquant)
 *  - coaching-service         : offres de coaching du jeu de l'offre + créneaux libres (tolérant aux pannes)
 */
@Service
public class PartnerService {

    private static final Logger log = LoggerFactory.getLogger(PartnerService.class);

    private final MatchTournamentClient matchClient;
    private final CoachingClient coachingClient;
    private final RatingClient ratingClient;

    /** Nom Eureka du service qui tient le classement. */
    @Value("${recruitment.rating-service:match-tournament-service}")
    private String ratingService;

    /** true : si match-tournament-service est arrêté, la candidature est refusée (503). */
    @Value("${recruitment.sync.strict:false}")
    private boolean strict;

    public PartnerService(MatchTournamentClient matchClient, CoachingClient coachingClient, RatingClient ratingClient) {
        this.matchClient = matchClient;
        this.coachingClient = coachingClient;
        this.ratingClient = ratingClient;
    }

    /** Vérifie qu'un tournoi existe (toujours bloquant : on ne référence pas un tournoi inconnu). */
    public TournamentDto requireTournament(Long tournamentId) {
        try {
            TournamentDto tournament = matchClient.getTournament(tournamentId);
            if (tournament == null) {
                throw new ResourceNotFoundException("Tournoi " + tournamentId + " introuvable");
            }
            return tournament;
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Tournoi " + tournamentId + " introuvable");
        } catch (FeignException.Unauthorized e) {
            throw new ServiceUnavailableException("Le service des tournois a refusé l'appel (connexion requise)");
        } catch (FeignException.Forbidden e) {
            throw new ServiceUnavailableException("Le service des tournois a refusé l'appel (connexion requise)");
        } catch (RuntimeException e) {
            throw new ServiceUnavailableException("Le service des tournois ne répond pas");
        }
    }

    /**
     * Éligibilité d'un joueur : son Elo (match-tournament-service) doit atteindre le minimum de l'offre.
     * Rating inconnu (404) : on laisse postuler. Service arrêté : refus (503) seulement en mode strict.
     */
    public void checkEligibility(Opening opening, String playerId) {
        if (opening.getMinElo() == null) {
            return;
        }
        PlayerRatingDto rating = null;
        try {
            rating = ratingClient.getPlayerRating(playerId, opening.getGameId());
        } catch (FeignException.NotFound e) {
            log.info("No rating for player {} on game {}: eligibility not checked", playerId, opening.getGameId());
        } catch (RuntimeException e) {
            if (strict) {
                throw new ServiceUnavailableException("Le service " + ratingService + " ne répond pas");
            }
            log.warn("{} unavailable, eligibility skipped: {}", ratingService, e.getMessage());
        }
        if (rating != null && rating.elo() != null && rating.elo() < opening.getMinElo()) {
            throw new IllegalStateException("Ton ELO (" + rating.elo()
                    + ") est inférieur au minimum demandé (" + opening.getMinElo() + ")");
        }
    }

    /** Vue agrégée des autres microservices pour une offre. Un service arrêté ne fait jamais échouer l'appel. */
    public Map<String, Object> ecosystem(Opening opening) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (opening.getTournamentId() != null) {
            result.put("tournament", call("match-tournament-service",
                    () -> matchClient.getTournament(opening.getTournamentId())));
        }
        result.put("coaching", call("coaching-service", () -> coachingForGame(opening.getGameId())));
        return result;
    }

    /**
     * Offres de coaching actives pour un jeu (coaching-service n'a pas de filtre par jeu : on filtre ici),
     * avec le nombre de créneaux libres de chaque coach (limité à 5 coachs pour borner les appels).
     */
    private List<Map<String, Object>> coachingForGame(Long gameId) {
        List<CoachingOfferDto> offers = coachingClient.listOffers();
        List<Map<String, Object>> result = new ArrayList<>();
        java.util.Map<String, Integer> slotsByCoach = new java.util.HashMap<>();
        for (CoachingOfferDto offer : offers) {
            if (!offer.active() || gameId == null || !gameId.equals(offer.gameId())) {
                continue;
            }
            Integer freeSlots = null;
            if (slotsByCoach.containsKey(offer.coachId())) {
                freeSlots = slotsByCoach.get(offer.coachId());
            } else if (slotsByCoach.size() < 5) {
                try {
                    freeSlots = coachingClient.freeSlots(offer.coachId()).size();
                } catch (RuntimeException e) {
                    log.warn("coaching-service slots call failed for coach {}: {}", offer.coachId(), e.getMessage());
                }
                slotsByCoach.put(offer.coachId(), freeSlots);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("offerId", offer.id());
            row.put("coachId", offer.coachId());
            row.put("title", offer.title());
            row.put("level", offer.level());
            row.put("price", offer.price());
            row.put("durationMinutes", offer.durationMinutes());
            row.put("freeSlots", freeSlots);
            result.add(row);
        }
        return result;
    }

    private Map<String, Object> call(String service, Supplier<Object> supplier) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("service", service);
        try {
            out.put("available", true);
            out.put("data", supplier.get());
        } catch (RuntimeException e) {
            out.put("available", false);
            out.put("data", null);
            out.put("reason", e.getClass().getSimpleName());
            log.warn("{} call failed: {}", service, e.getMessage());
        }
        return out;
    }
}
