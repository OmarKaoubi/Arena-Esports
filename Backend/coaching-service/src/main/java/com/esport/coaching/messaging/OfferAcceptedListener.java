package com.esport.coaching.messaging;

import com.esport.coaching.entity.OrganizationMembership;
import com.esport.coaching.repository.OrganizationMembershipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** 📥 Reçoit "offer.accepted" (Yasmine) et met à jour la copie locale des membres d'organisation. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferAcceptedListener {

    private final OrganizationMembershipRepository membershipRepository;

    @Transactional
    @RabbitListener(queues = RecruitmentMessagingConfig.OFFER_ACCEPTED_QUEUE)
    public void onOfferAccepted(OfferAcceptedEvent event) {
        log.info("📥 offer.accepted reçu : joueur n°{} a rejoint l'organisation {} (candidature {})",
                event.playerId(), event.organizationId(), event.applicationId());

        // Un joueur = une seule ligne : on crée ou on met à jour (le message peut arriver 2 fois)
        OrganizationMembership membership = membershipRepository.findByPlayerNumber(event.playerId())
                .orElseGet(() -> OrganizationMembership.builder().playerNumber(event.playerId()).build());

        membership.setOrganizationId(event.organizationId());
        membership.setGameId(event.gameId());
        membership.setApplicationId(event.applicationId());
        membership.setAcceptedAt(event.acceptedAt());
        membership.setReceivedAt(Instant.now());
        membershipRepository.save(membership);
    }
}