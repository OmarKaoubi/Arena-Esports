package com.esport.recruitment_service.service;

import com.esport.recruitment_service.dto.OpeningRequest;
import com.esport.recruitment_service.dto.OpeningResponse;
import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.client.TournamentDto;
import com.esport.recruitment_service.config.RabbitConfig;
import com.esport.recruitment_service.exception.ResourceNotFoundException;
import com.esport.recruitment_service.messaging.OpeningClosedEvent;
import com.esport.recruitment_service.messaging.OpeningPublishedEvent;
import com.esport.recruitment_service.messaging.RecruitmentEventPublisher;
import com.esport.recruitment_service.repository.ApplicationRepository;
import com.esport.recruitment_service.repository.OpeningRepository;
import com.esport.recruitment_service.security.Me;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OpeningService {

    private final OpeningRepository openingRepository;
    private final ApplicationRepository applicationRepository;
    private final PartnerService partnerService;
    private final RecruitmentEventPublisher eventPublisher;
    private final Me me;

    @Transactional
    public OpeningResponse create(OpeningRequest request) {
        checkTournament(request.tournamentId(), request.gameId());
        Opening opening = Opening.builder()
                .organizationId(request.organizationId())
                .recruiterId(me.id())
                .gameId(request.gameId())
                .tournamentId(request.tournamentId())
                .title(request.title())
                .description(request.description())
                .requiredRole(request.requiredRole())
                .minElo(request.minElo())
                .region(request.region())
                .deadline(request.deadline())
                .build();
        Opening saved = openingRepository.save(opening);
        eventPublisher.publishAfterCommit(RabbitConfig.OPENING_PUBLISHED_KEY, new OpeningPublishedEvent(
                saved.getId(), saved.getOrganizationId(), saved.getGameId(), saved.getTournamentId(),
                saved.getTitle(), saved.getRequiredRole(), saved.getMinElo(), saved.getRegion(),
                saved.getDeadline(), Instant.now()));
        return OpeningResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<OpeningResponse> findAll(Long gameId, OpeningStatus status, Long organizationId) {
        List<Opening> openings;
        if (organizationId != null) {
            openings = openingRepository.findByOrganizationId(organizationId);
        } else if (gameId != null && status != null) {
            openings = openingRepository.findByGameIdAndStatus(gameId, status);
        } else if (gameId != null) {
            openings = openingRepository.findByGameId(gameId);
        } else if (status != null) {
            openings = openingRepository.findByStatus(status);
        } else {
            openings = openingRepository.findAll();
        }
        return openings.stream().map(OpeningResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OpeningResponse findById(Long id) {
        return OpeningResponse.from(getOpening(id));
    }

    @Transactional
    public OpeningResponse update(Long id, OpeningRequest request) {
        Opening opening = getOpening(id);
        me.checkManages(opening);
        if (opening.getStatus() != OpeningStatus.OPEN) {
            throw new IllegalStateException("Seule une offre ouverte peut être modifiée");
        }
        checkTournament(request.tournamentId(), request.gameId());
        opening.setOrganizationId(request.organizationId());
        opening.setGameId(request.gameId());
        opening.setTournamentId(request.tournamentId());
        opening.setTitle(request.title());
        opening.setDescription(request.description());
        opening.setRequiredRole(request.requiredRole());
        opening.setMinElo(request.minElo());
        opening.setRegion(request.region());
        opening.setDeadline(request.deadline());
        return OpeningResponse.from(openingRepository.save(opening));
    }

    @Transactional
    public OpeningResponse close(Long id) {
        Opening opening = getOpening(id);
        me.checkManages(opening);
        if (opening.getStatus() == OpeningStatus.CLOSED) {
            throw new IllegalStateException("Cette offre est déjà fermée");
        }
        opening.setStatus(OpeningStatus.CLOSED);
        Opening saved = openingRepository.save(opening);
        eventPublisher.publishAfterCommit(RabbitConfig.OPENING_CLOSED_KEY, new OpeningClosedEvent(
                saved.getId(), saved.getOrganizationId(), saved.getGameId(), Instant.now()));
        return OpeningResponse.from(saved);
    }

    /** Communication synchrone : vue de l'offre enrichie par coaching et le tournoi. */
    public java.util.Map<String, Object> ecosystem(Long id) {
        return partnerService.ecosystem(getOpening(id));
    }

    @Transactional
    public void delete(Long id) {
        Opening opening = getOpening(id);
        me.checkManages(opening);
        applicationRepository.deleteByOpeningId(id);
        openingRepository.delete(opening);
    }

    /** Communication synchrone (Feign) : le tournoi référencé doit exister et porter sur le même jeu. */
    private void checkTournament(Long tournamentId, Long gameId) {
        if (tournamentId == null) {
            return;
        }
        TournamentDto tournament = partnerService.requireTournament(tournamentId);
        if (tournament.gameId() != null && !tournament.gameId().equals(gameId)) {
            throw new IllegalArgumentException("Le tournoi " + tournamentId
                    + " porte sur le jeu " + tournament.gameId() + ", pas sur le jeu " + gameId);
        }
    }

    private Opening getOpening(Long id) {
        return openingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offre " + id + " introuvable"));
    }
}
