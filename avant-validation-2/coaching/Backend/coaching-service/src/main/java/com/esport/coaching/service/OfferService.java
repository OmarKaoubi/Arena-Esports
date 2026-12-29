package com.esport.coaching.service;

import com.esport.coaching.client.ProfileClient;
import com.esport.coaching.dto.OfferRequest;
import com.esport.coaching.dto.OfferResponse;
import com.esport.coaching.entity.CoachingOffer;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ForbiddenActionException;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.repository.CoachingOfferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OfferService {

    private final CoachingOfferRepository offerRepository;
    private final ProfileClient profileClient;          // ⬇️ NOUVEAU : client Feign vers profile-service

    // ---------- CREATE ----------
    public OfferResponse create(String coachId, OfferRequest req) {
        ensureCoachValidated(coachId);                   // ⬇️ NOUVEAU : appel SYNCHRONE Coaching → Profile
        CoachingOffer offer = CoachingOffer.builder()
                .coachId(coachId)
                .gameId(req.gameId())
                .title(req.title())
                .description(req.description())
                .level(req.level())
                .price(req.price())
                .durationMinutes(req.durationMinutes())
                .build();
        return OfferResponse.from(offerRepository.save(offer));
    }

    // ---------- READ ----------
    @Transactional(readOnly = true)
    public List<OfferResponse> findAllActive() {
        return offerRepository.findAll().stream()
                .filter(CoachingOffer::isActive)
                .map(OfferResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OfferResponse getById(Long id) {
        return OfferResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> byCoach(String coachId) {
        return offerRepository.findByCoachIdAndActiveTrue(coachId).stream()
                .map(OfferResponse::from)
                .toList();
    }

    // ---------- UPDATE ----------
    public OfferResponse update(String coachId, Long id, OfferRequest req) {
        CoachingOffer offer = getOwned(coachId, id);
        offer.setGameId(req.gameId());
        offer.setTitle(req.title());
        offer.setDescription(req.description());
        offer.setLevel(req.level());
        offer.setPrice(req.price());
        offer.setDurationMinutes(req.durationMinutes());
        return OfferResponse.from(offer);
    }

    // ---------- DELETE (logique) ----------
    public void deactivate(String coachId, Long id) {
        getOwned(coachId, id).setActive(false);
    }

    /** Compte du coach supprimé : ses offres ne sont plus proposées. */
    public void deactivateAllOf(String coachId) {
        offerRepository.findByCoachIdAndActiveTrue(coachId).forEach(o -> o.setActive(false));
    }

    // ---------- Méthodes utilitaires ----------
    public CoachingOffer find(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offre", id));
    }

    // ⬇️ NOUVEAU : demande à profile-service si le coach a été validé par un admin
    public void ensureCoachValidated(String coachId) {
        if (!profileClient.getCoachValidation(coachId).validated())
            throw new BusinessException("Ce profil coach n'est pas encore validé par un administrateur");
    }

    private CoachingOffer getOwned(String coachId, Long id) {
        CoachingOffer offer = find(id);
        if (!offer.getCoachId().equals(coachId))
            throw new ForbiddenActionException("Cette offre ne vous appartient pas");
        return offer;
    }
}