package com.esport.recruitment_service.service;

import com.esport.recruitment_service.dto.ApplicationRequest;
import com.esport.recruitment_service.dto.ApplicationResponse;
import com.esport.recruitment_service.entity.Application;
import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.enums.ApplicationStatus;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.client.PlayerClient;
import com.esport.recruitment_service.exception.ResourceNotFoundException;
import com.esport.recruitment_service.exception.ServiceUnavailableException;
import com.esport.recruitment_service.messaging.OfferAcceptedEvent;
import com.esport.recruitment_service.messaging.RecruitmentEventPublisher;
import com.esport.recruitment_service.repository.ApplicationRepository;
import com.esport.recruitment_service.repository.OpeningRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final OpeningRepository openingRepository;
    private final RecruitmentEventPublisher eventPublisher;
    private final PlayerClient playerClient;

    @Transactional
    public ApplicationResponse apply(ApplicationRequest request) {
        Opening opening = openingRepository.findById(request.openingId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Opening " + request.openingId() + " not found"));

        if (opening.getStatus() != OpeningStatus.OPEN) {
            throw new IllegalStateException("Opening is not OPEN");
        }
        if (opening.getDeadline() != null && opening.getDeadline().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Opening deadline has passed");
        }
        verifyPlayerExists(request.playerId());
        if (applicationRepository.existsByOpeningIdAndPlayerId(opening.getId(), request.playerId())) {
            throw new IllegalStateException("Player already applied to this opening");
        }

        Application application = Application.builder()
                .opening(opening)
                .playerId(request.playerId())
                .message(request.message())
                .build();
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long openingId, Long playerId) {
        List<Application> applications;
        if (openingId != null) {
            applications = applicationRepository.findByOpeningId(openingId);
        } else if (playerId != null) {
            applications = applicationRepository.findByPlayerId(playerId);
        } else {
            applications = applicationRepository.findAll();
        }
        return applications.stream().map(ApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id) {
        return ApplicationResponse.from(getApplication(id));
    }

    @Transactional
    public ApplicationResponse accept(Long id) {
        Application application = getPending(id, "accepted");
        application.setStatus(ApplicationStatus.ACCEPTED);
        Application saved = applicationRepository.save(application);

        Opening opening = saved.getOpening();
        OfferAcceptedEvent event = new OfferAcceptedEvent(
                saved.getId(),
                opening.getId(),
                opening.getOrganizationId(),
                opening.getGameId(),
                saved.getPlayerId(),
                Instant.now()
        );
        publishAfterCommit(event);
        return ApplicationResponse.from(saved);
    }

    @Transactional
    public ApplicationResponse reject(Long id) {
        Application application = getPending(id, "rejected");
        application.setStatus(ApplicationStatus.REJECTED);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional
    public ApplicationResponse withdraw(Long id) {
        Application application = getPending(id, "withdrawn");
        application.setStatus(ApplicationStatus.WITHDRAWN);
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional
    public void delete(Long id) {
        applicationRepository.delete(getApplication(id));
    }

    /** Communication synchrone (OpenFeign) : on interroge player-service par son nom Eureka. */
    private void verifyPlayerExists(Long playerId) {
        try {
            playerClient.getPlayer(playerId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Player " + playerId + " not found");
        } catch (FeignException e) {
            throw new ServiceUnavailableException("player-service is unavailable");
        }
    }

    private Application getPending(Long id, String action) {
        Application application = getApplication(id);
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new IllegalStateException("Only a PENDING application can be " + action);
        }
        return application;
    }

    private Application getApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application " + id + " not found"));
    }

    private void publishAfterCommit(OfferAcceptedEvent event) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventPublisher.publishOfferAccepted(event);
            }
        });
    }
}
