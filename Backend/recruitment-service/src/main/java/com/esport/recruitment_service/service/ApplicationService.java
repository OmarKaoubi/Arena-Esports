package com.esport.recruitment_service.service;

import com.esport.recruitment_service.dto.ApplicationRequest;
import com.esport.recruitment_service.dto.ApplicationResponse;
import com.esport.recruitment_service.entity.Application;
import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.enums.ApplicationStatus;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.config.RabbitConfig;
import com.esport.recruitment_service.exception.ForbiddenException;
import com.esport.recruitment_service.exception.ResourceNotFoundException;
import com.esport.recruitment_service.messaging.ApplicationSubmittedEvent;
import com.esport.recruitment_service.messaging.OfferAcceptedEvent;
import com.esport.recruitment_service.messaging.RecruitmentEventPublisher;
import com.esport.recruitment_service.repository.ApplicationRepository;
import com.esport.recruitment_service.repository.OpeningRepository;
import com.esport.recruitment_service.security.Me;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final OpeningRepository openingRepository;
    private final RecruitmentEventPublisher eventPublisher;
    private final PartnerService partnerService;
    private final Me me;

    @Transactional
    public ApplicationResponse apply(ApplicationRequest request) {
        Opening opening = openingRepository.findById(request.openingId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Offre " + request.openingId() + " introuvable"));

        if (opening.getStatus() != OpeningStatus.OPEN) {
            throw new IllegalStateException("Cette offre n'est plus ouverte");
        }
        if (opening.getDeadline() != null && opening.getDeadline().isBefore(LocalDate.now())) {
            throw new IllegalStateException("La date limite de cette offre est passée");
        }
        String playerId = me.applicant(request.playerId());
        if (playerId.equals(opening.getRecruiterId())) {
            throw new IllegalStateException("Tu ne peux pas postuler à ta propre offre");
        }
        if (applicationRepository.existsByOpeningIdAndPlayerId(opening.getId(), playerId)) {
            throw new IllegalStateException("Candidature déjà envoyée pour cette offre");
        }
        partnerService.checkEligibility(opening, playerId);

        Application application = Application.builder()
                .opening(opening)
                .playerId(playerId)
                .message(request.message())
                .build();
        Application saved = applicationRepository.save(application);
        eventPublisher.publishAfterCommit(RabbitConfig.APPLICATION_SUBMITTED_KEY, new ApplicationSubmittedEvent(
                saved.getId(), opening.getId(), opening.getOrganizationId(), opening.getGameId(),
                saved.getPlayerId(), opening.getRecruiterId(), opening.getTitle(), Instant.now()));
        return ApplicationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long openingId, String playerId) {
        List<Application> applications;
        if (openingId != null) {
            applications = applicationRepository.findByOpeningId(openingId);
        } else if (playerId != null) {
            applications = applicationRepository.findByPlayerId(playerId);
        } else {
            applications = applicationRepository.findAll();
        }
        return applications.stream()
                .filter(a -> openingId == null || playerId == null || a.getPlayerId().equals(playerId))
                .filter(me::sees)
                .map(ApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id) {
        Application application = getApplication(id);
        if (!me.sees(application)) {
            throw new ForbiddenException("Cette candidature ne te concerne pas");
        }
        return ApplicationResponse.from(application);
    }

    @Transactional
    public ApplicationResponse accept(Long id) {
        Application application = getApplication(id);
        me.checkManages(application.getOpening());
        checkPending(application, "acceptée");
        application.setStatus(ApplicationStatus.ACCEPTED);
        Application saved = applicationRepository.save(application);

        Opening opening = saved.getOpening();
        OfferAcceptedEvent event = new OfferAcceptedEvent(
                saved.getId(),
                opening.getId(),
                opening.getOrganizationId(),
                opening.getGameId(),
                saved.getPlayerId(),
                opening.getTitle(),
                Instant.now()
        );
        eventPublisher.publishAfterCommit(RabbitConfig.OFFER_ACCEPTED_KEY, event);
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public ApplicationResponse reject(Long id) {
        Application application = getApplication(id);
        me.checkManages(application.getOpening());
        checkPending(application, "refusée");
        application.setStatus(ApplicationStatus.REJECTED);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional
    public ApplicationResponse withdraw(Long id) {
        Application application = getApplication(id);
        if (!me.isApplicant(application)) {
            throw new ForbiddenException("Seul le joueur peut retirer sa candidature");
        }
        checkPending(application, "retirée");
        application.setStatus(ApplicationStatus.WITHDRAWN);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional
    public void delete(Long id) {
        Application application = getApplication(id);
        me.checkManages(application.getOpening());
        applicationRepository.delete(application);
    }

    private void checkPending(Application application, String action) {
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new IllegalStateException("Seule une candidature en attente peut être " + action);
        }
    }

    private Application getApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature " + id + " introuvable"));
    }
}
