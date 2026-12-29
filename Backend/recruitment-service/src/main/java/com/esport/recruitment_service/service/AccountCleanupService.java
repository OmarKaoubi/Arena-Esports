package com.esport.recruitment_service.service;

import com.esport.recruitment_service.config.RabbitConfig;
import com.esport.recruitment_service.enums.ApplicationStatus;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.messaging.OpeningClosedEvent;
import com.esport.recruitment_service.messaging.RecruitmentEventPublisher;
import com.esport.recruitment_service.repository.ApplicationRepository;
import com.esport.recruitment_service.repository.OpeningRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Compte supprimé : rien ne doit rester en attente d'une réponse. Sans effet si le message arrive deux fois. */
@Service
public class AccountCleanupService {

    private static final Logger log = LoggerFactory.getLogger(AccountCleanupService.class);

    private final ApplicationRepository applications;
    private final OpeningRepository openings;
    private final RecruitmentEventPublisher events;

    public AccountCleanupService(ApplicationRepository applications, OpeningRepository openings, RecruitmentEventPublisher events) {
        this.applications = applications;
        this.openings = openings;
        this.events = events;
    }

    @Transactional
    public void accountDeleted(String accountId) {
        var pending = applications.findByPlayerIdAndStatus(accountId, ApplicationStatus.PENDING);
        pending.forEach(a -> a.setStatus(ApplicationStatus.WITHDRAWN));
        var open = openings.findByRecruiterIdAndStatus(accountId, OpeningStatus.OPEN);
        open.forEach(o -> {
            o.setStatus(OpeningStatus.CLOSED);
            events.publishAfterCommit(RabbitConfig.OPENING_CLOSED_KEY,
                    new OpeningClosedEvent(o.getId(), o.getOrganizationId(), o.getGameId(), Instant.now()));
        });
        log.info("[async] player.deleted: account {}, {} application(s) withdrawn, {} opening(s) closed",
                accountId, pending.size(), open.size());
    }
}
