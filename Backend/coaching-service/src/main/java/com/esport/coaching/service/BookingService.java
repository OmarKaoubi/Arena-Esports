package com.esport.coaching.service;

import com.esport.coaching.config.BookingRules;
import com.esport.coaching.client.RecruitmentClient;
import com.esport.coaching.client.WalletClient;
import com.esport.coaching.client.WalletResponse;
import com.esport.coaching.dto.BookingRequest;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.entity.*;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ForbiddenActionException;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.messaging.CoachingEvents;
import com.esport.coaching.messaging.CoachingEvents.CoachingBooked;
import com.esport.coaching.messaging.CoachingEvents.CoachingCancelled;
import com.esport.coaching.messaging.CoachingEvents.CoachingCompleted;
import com.esport.coaching.messaging.CoachingEvents.CoachingConfirmed;
import com.esport.coaching.messaging.CoachingEvents.WalletHistoryEvent;   // A2
import com.esport.coaching.notification.PaymentConfirmedEvent;           // ⬇️ NOUVEAU (e-mail)
import com.esport.coaching.payment.StripePaymentService;
import com.esport.coaching.repository.AvailabilitySlotRepository;
import com.esport.coaching.repository.BookingRepository;
import com.esport.coaching.repository.OrganizationMembershipRepository;   // A1
import com.esport.coaching.security.CurrentUser;
import com.stripe.model.PaymentIntent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;                                          // ⬇️ NOUVEAU
import org.springframework.security.core.context.SecurityContextHolder;                           // ⬇️ NOUVEAU
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken; // ⬇️ NOUVEAU
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {

    /** Réduction de 20 % pour les membres d'une organisation */
    private static final BigDecimal ORGANIZATION_DISCOUNT = new BigDecimal("0.80");

    private final BookingRepository bookingRepository;
    private final AvailabilitySlotRepository slotRepository;
    private final OfferService offerService;
    private final AvailabilityService availabilityService;
    private final StripePaymentService stripe;            // paiement Stripe (mode test)
    private final WalletClient walletClient;              // S1 : appel synchrone vers wallet-service (Arij)
    private final RecruitmentClient recruitmentClient;    // S2 : appel synchrone vers recruitment-service (Yasmine)
    private final OrganizationMembershipRepository membershipRepository;   // A1 : copie locale remplie par RabbitMQ
    private final BookingRules rules;                     // portefeuille obligatoire ou non
    private final ApplicationEventPublisher events;

    // ================= JOUEUR : réserver =================
    public BookingResponse book(String playerId, BookingRequest req) {
        CoachingOffer offer = offerService.find(req.offerId());
        AvailabilitySlot slot = availabilityService.find(req.slotId());

        // --- Règles métier ---
        if (!offer.isActive())
            throw new BusinessException("Cette offre n'est plus disponible");
        if (offer.getCoachId().equals(playerId))
            throw new BusinessException("Vous ne pouvez pas réserver votre propre offre");
        if (!slot.getCoachId().equals(offer.getCoachId()))
            throw new BusinessException("Ce créneau n'appartient pas au coach de cette offre");
        if (slot.isBooked())
            throw new BusinessException("Ce créneau est déjà réservé");
        if (slot.getStartAt().isBefore(LocalDateTime.now()))
            throw new BusinessException("Ce créneau est déjà passé");

        // --- Appel SYNCHRONE Coaching → Profile ---
        offerService.ensureCoachValidated(offer.getCoachId());

        // Numéro de joueur partagé (claim "player_id" du token Keycloak)
        // (facultatif : sans numéro, le portefeuille est retrouvé avec l'identifiant Keycloak)
        Long playerNumber = CurrentUser.playerNumberOrNull();
        String sharedId = CurrentUser.sharedId();

        // A1 — Le joueur est-il membre d'une organisation ? → 20 % de réduction
        //    S2 (synchrone)  : on demande à recruitment-service (Yasmine)
        //    A1 (asynchrone) : on regarde la copie locale remplie par l'événement "offer.accepted"
        //    Si recruitment est arrêté, la copie locale prend le relais (services découplés)
        boolean acceptedInRecruitment = recruitmentClient.findByPlayer(sharedId).stream()
                .anyMatch(a -> "ACCEPTED".equals(a.status()));
        boolean knownLocally = membershipRepository.existsByPlayerId(sharedId);
        boolean organizationMember = acceptedInRecruitment || knownLocally;

        BigDecimal price = organizationMember
                ? offer.getPrice().multiply(ORGANIZATION_DISCOUNT).setScale(2, RoundingMode.HALF_UP)
                : offer.getPrice();
        if (organizationMember)
            log.info("Joueur {} membre d'une organisation (recruitment={}, copie locale={}) : réduction de 20 % ({} → {})",
                    sharedId, acceptedInRecruitment, knownLocally, offer.getPrice(), price);

        // S1 — Appel SYNCHRONE Coaching → Wallet (Arij) : le joueur a-t-il assez de coins ?
        //    Règle : 10 coins par unité de prix (30.00 → 300 coins)
        if (rules.walletRequired()) {
            int requiredCoins = price.multiply(BigDecimal.TEN).intValue();
            WalletResponse wallet = walletClient.getByPlayer(sharedId);
            int balance = (wallet.balance() == null) ? 0 : wallet.balance();
            if (balance < requiredCoins)
                throw new BusinessException("Solde insuffisant : " + balance + " coins, " + requiredCoins + " requis");
            log.info("Wallet OK pour le joueur {} : {} coins (≥ {})", wallet.playerId(), balance, requiredCoins);
        }

        // --- On bloque le créneau et on enregistre la réservation (au prix éventuellement réduit) ---
        slot.setBooked(true);
        Booking booking = bookingRepository.save(Booking.builder()
                .offer(offer)
                .slotId(slot.getId())
                .coachId(offer.getCoachId())
                .playerId(playerId)
                .playerNumber(playerNumber)                // gardé pour les événements de fin de séance
                .startAt(slot.getStartAt())
                .endAt(slot.getEndAt())
                .price(price)                              // prix réduit si membre
                .build());

        // Stripe : on crée l'intention de paiement (rien n'est encore débité)
        //    Si Stripe est injoignable → 503 et TOUT est annulé (rollback : le créneau est libéré)
        PaymentIntent intent = stripe.createPaymentIntent(price, booking.getId(), playerId);
        booking.setPaymentId(intent.getId());              // ex : "pi_3Q..."
        booking.setPaymentStatus(PaymentStatus.UNPAID);    // le joueur doit maintenant payer

        // Événement ASYNCHRONE (envoyé à RabbitMQ après le commit)
        publish(CoachingEvents.BOOKED, new CoachingBooked(
                booking.getId(), booking.getCoachId(), playerId, offer.getId(),
                offer.getTitle(), booking.getStartAt(), booking.getPrice(), Instant.now()));

        return BookingResponse.from(booking);
    }

    // ================= JOUEUR : payer sa réservation (Stripe, côté serveur — Postman) =================
    public BookingResponse pay(String playerId, Long bookingId, String paymentMethod) {
        Booking b = find(bookingId);

        if (!b.getPlayerId().equals(playerId))
            throw new ForbiddenActionException("Vous ne pouvez payer que vos propres réservations");
        if (b.getStatus() != BookingStatus.PENDING)
            throw new BusinessException("Seule une réservation en attente (PENDING) peut être payée");
        if (b.getPaymentStatus() == PaymentStatus.PAID)
            throw new BusinessException("Cette réservation est déjà payée");

        // Carte refusée → BusinessException (409) : la réservation reste PENDING/UNPAID, on peut réessayer
        PaymentIntent intent = stripe.confirm(b.getPaymentId(), paymentMethod);

        if ("succeeded".equals(intent.getStatus())) {
            b.setPaymentStatus(PaymentStatus.PAID);
            log.info("Réservation {} payée (Stripe {})", b.getId(), intent.getId());
            notifyPaid(b);                                 // ⬇️ NOUVEAU : e-mail au joueur (après le commit)
        } else {
            throw new BusinessException("Paiement non finalisé (statut Stripe : " + intent.getStatus() + ")");
        }
        return BookingResponse.from(b);
    }

    // Stripe Elements : le front affiche le formulaire de carte avec ce secret
    @Transactional(readOnly = true)
    public String clientSecret(String playerId, Long bookingId) {
        Booking b = find(bookingId);
        if (!b.getPlayerId().equals(playerId))
            throw new ForbiddenActionException("Vous ne pouvez payer que vos propres réservations");
        if (b.getStatus() != BookingStatus.PENDING)
            throw new BusinessException("Seule une réservation en attente (PENDING) peut être payée");
        if (b.getPaymentStatus() == PaymentStatus.PAID)
            throw new BusinessException("Cette réservation est déjà payée");
        return stripe.retrieve(b.getPaymentId()).getClientSecret();
    }

    // Après le paiement dans le navigateur, on VÉRIFIE chez Stripe (on ne croit pas le front)
    public BookingResponse syncPayment(String playerId, Long bookingId) {
        Booking b = find(bookingId);
        if (!b.getPlayerId().equals(playerId))
            throw new ForbiddenActionException("Vous ne pouvez payer que vos propres réservations");
        if (b.getPaymentStatus() == PaymentStatus.PAID)
            return BookingResponse.from(b);                       // déjà payée : rien à faire

        PaymentIntent intent = stripe.retrieve(b.getPaymentId());
        if (!"succeeded".equals(intent.getStatus()))
            throw new BusinessException("Paiement non finalisé (statut Stripe : " + intent.getStatus() + ")");

        b.setPaymentStatus(PaymentStatus.PAID);
        log.info("Réservation {} payée via Stripe Elements ({})", b.getId(), intent.getId());
        notifyPaid(b);                                            // ⬇️ NOUVEAU : e-mail au joueur (après le commit)
        return BookingResponse.from(b);
    }

    // ================= COACH : confirmer =================
    public BookingResponse confirm(String coachId, Long bookingId) {
        Booking b = findForCoach(coachId, bookingId);
        b.confirm();   // exige PENDING + PAID
        publish(CoachingEvents.CONFIRMED, new CoachingConfirmed(
                b.getId(), b.getCoachId(), b.getPlayerId(), b.getStartAt(), Instant.now()));
        return BookingResponse.from(b);
    }

    // ================= COACH : terminer =================
    // A2 — deux messages asynchrones sont publiés APRÈS le commit :
    //   1) "coaching.completed"            → contrat de coaching, pour tous les abonnés
    //   2) "inventory.coaching-completed"  → écouté par wallet-service (Arij), qui l'ajoute
    //      à l'historique du joueur SANS modification de son code (on respecte son format)
    public BookingResponse complete(String coachId, Long bookingId) {
        Booking b = findForCoach(coachId, bookingId);
        b.complete(LocalDateTime.now());

        publish(CoachingEvents.COMPLETED, new CoachingCompleted(
                b.getId(), b.getCoachId(), b.getPlayerId(),
                b.getPlayerNumber(),
                b.getOffer().getGameId(), b.getOffer().getDurationMinutes(), Instant.now()));

        int coins = b.getPrice().multiply(BigDecimal.TEN).intValue();   // même règle que S1 : 10 coins / €
        publish(CoachingEvents.WALLET_HISTORY, new WalletHistoryEvent(
                "COACHING_COMPLETED",
                b.getPlayerNumber() != null ? b.getPlayerNumber().toString() : b.getPlayerId(),
                b.getId(),
                "Séance de coaching terminée : " + b.getOffer().getTitle(),
                coins,
                LocalDateTime.now().toString()));

        log.info("📤 Séance {} terminée : coaching.completed + inventory.coaching-completed publiés (joueur n°{})",
                b.getId(), b.getPlayerNumber());
        return BookingResponse.from(b);
    }

    // ================= JOUEUR ou COACH : annuler =================
    public BookingResponse cancel(String userId, Long bookingId, String reason) {
        Booking b = find(bookingId);
        String by;
        if (b.getPlayerId().equals(userId)) by = "PLAYER";
        else if (b.getCoachId().equals(userId)) by = "COACH";
        else throw new ForbiddenActionException("Vous ne participez pas à cette réservation");
        doCancel(b, by, reason);
        return BookingResponse.from(b);
    }

    // ================= Compte supprimé (appelé par RabbitMQ) =================
    // Sans effet si le message arrive deux fois : il ne reste rien à annuler.
    public int accountDeleted(String userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Booking> upcoming = bookingRepository.findUpcomingOf(userId, now,
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED));
        // annulée « par » le compte supprimé : c'est donc l'autre personne qui est prévenue
        upcoming.forEach(b -> doCancel(b, b.getCoachId().equals(userId) ? "COACH" : "PLAYER", "Compte supprimé"));

        offerService.deactivateAllOf(userId);
        slotRepository.deleteAll(slotRepository.findByCoachIdAndBookedFalseAndStartAtAfterOrderByStartAt(userId, now));
        membershipRepository.findByPlayerId(userId).ifPresent(membershipRepository::delete);
        return upcoming.size();
    }

    // ================= Paiement asynchrone (appelé par RabbitMQ, étape 11.5) =================
    public void applyPaymentResult(Long bookingId, String paymentId, String status) {
        Booking b = bookingRepository.findById(bookingId).orElse(null);
        if (b == null) {
            log.warn("Paiement reçu pour une réservation inconnue : {}", bookingId);
            return;
        }
        b.setPaymentId(paymentId);
        if ("SUCCEEDED".equals(status)) {
            b.setPaymentStatus(PaymentStatus.PAID);
        } else if ("FAILED".equals(status) && b.getStatus() == BookingStatus.PENDING) {
            b.setPaymentStatus(PaymentStatus.FAILED);
            doCancel(b, "SYSTEM", "Paiement échoué");
        }
    }

    // ================= Lecture =================
    @Transactional(readOnly = true)
    public List<BookingResponse> forPlayer(String playerId) {
        return bookingRepository.findByPlayerIdOrderByStartAtDesc(playerId).stream()
                .map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> forCoach(String coachId) {
        return bookingRepository.findByCoachIdOrderByStartAtDesc(coachId).stream()
                .map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(String userId, Long id) {
        Booking b = find(id);
        if (!b.getPlayerId().equals(userId) && !b.getCoachId().equals(userId))
            throw new ForbiddenActionException("Accès refusé à cette réservation");
        return BookingResponse.from(b);
    }

    // ================= Utilitaires =================
    public Booking find(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Réservation", id));
    }

    private Booking findForCoach(String coachId, Long id) {
        Booking b = find(id);
        if (!b.getCoachId().equals(coachId))
            throw new ForbiddenActionException("Cette réservation ne vous concerne pas");
        return b;
    }

    // Annulation commune (joueur, coach ou système) + événement
    // Si la réservation était payée, on rembourse le joueur chez Stripe
    private void doCancel(Booking b, String by, String reason) {
        b.cancel(by, reason);                                                          // vérifie les règles d'annulation
        slotRepository.findById(b.getSlotId()).ifPresent(s -> s.setBooked(false));   // libère le créneau

        if (b.getPaymentStatus() == PaymentStatus.PAID) {
            stripe.refund(b.getPaymentId());               // si Stripe échoue → 503 et TOUT est annulé (rollback)
            b.setPaymentStatus(PaymentStatus.REFUNDED);
            log.info("Réservation {} annulée par {} : paiement {} remboursé", b.getId(), by, b.getPaymentId());
        }

        publish(CoachingEvents.CANCELLED, new CoachingCancelled(
                b.getId(), b.getCoachId(), b.getPlayerId(), by, reason, b.getPaymentId(), Instant.now()));
    }

    // ⬇️ NOUVEAU — prépare l'e-mail de confirmation de paiement (envoyé APRÈS le commit)
    private void notifyPaid(Booking b) {
        events.publishEvent(new PaymentConfirmedEvent(
                b.getId(), claim("email"), claim("preferred_username"),
                b.getOffer().getTitle(), b.getPrice(), b.getStartAt()));
    }

    // ⬇️ NOUVEAU — lit une information du jeton Keycloak du joueur connecté (null si absente)
    private String claim(String name) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth instanceof JwtAuthenticationToken jwt) ? jwt.getToken().getClaimAsString(name) : null;
    }

    // Annonce l'événement à Spring ; EventPublisher l'enverra APRÈS le commit
    private void publish(String routingKey, Object payload) {
        events.publishEvent(new CoachingEvents.Outgoing(routingKey, payload));
    }
}