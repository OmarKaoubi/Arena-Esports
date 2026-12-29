package com.esport.match_tournament_service.notification;

import com.esport.match_tournament_service.entity.Player;
import com.esport.match_tournament_service.messaging.CoachingEvent;
import com.esport.match_tournament_service.messaging.RecruitmentEvent;
import com.esport.match_tournament_service.messaging.StreamStartedEvent;
import com.esport.match_tournament_service.repository.PlayerRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import com.esport.match_tournament_service.entity.Tournament;
import com.esport.match_tournament_service.entity.TournamentRegistration;
import com.esport.match_tournament_service.enums.TournamentStatus;
import com.esport.match_tournament_service.repository.TournamentRegistrationRepository;
import com.esport.match_tournament_service.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Notifications « le tournoi va commencer » : un planificateur parcourt les tournois OUVERTS qui démarrent bientôt et
 * prévient chaque joueur inscrit, une seule fois par palier (moins de 24 h, puis moins d'1 h).
 * Un joueur qui s'inscrit après le début d'un palier est prévenu au passage suivant du planificateur.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH:mm", Locale.FRENCH);

    private final NotificationRepository notificationRepository;
    private final TournamentRepository tournamentRepository;
    private final TournamentRegistrationRepository registrationRepository;
    private final PlayerRepository playerRepository;

    @Value("${app.notifications.soon-hours:1}")
    private long soonHours;
    @Value("${app.notifications.tomorrow-hours:24}")
    private long tomorrowHours;

    // ------------------------------------------------------------------------------------------ planificateur

    @Scheduled(fixedDelayString = "${app.notifications.poll-ms:60000}", initialDelayString = "${app.notifications.initial-delay-ms:15000}")
    public void notifyUpcomingTournaments() {
        try {
            int created = scan(LocalDateTime.now());
            if (created > 0) {
                log.info("{} notification(s) « tournoi bientôt » créée(s)", created);
            }
        } catch (RuntimeException e) {
            log.warn("Analyse des tournois à venir impossible : {}", e.toString());
        }
    }

    /** Crée les notifications manquantes pour l'instant {@code now}. Renvoie le nombre créé. */
    @Transactional
    public int scan(LocalDateTime now) {
        int created = 0;
        List<Tournament> upcoming = tournamentRepository.findUpcoming(TournamentStatus.OPEN, now, now.plusHours(tomorrowHours));
        for (Tournament t : upcoming) {
            boolean soon = !t.getStartDate().isAfter(now.plusHours(soonHours));
            NotificationType type = soon ? NotificationType.TOURNAMENT_STARTS_SOON : NotificationType.TOURNAMENT_STARTS_TOMORROW;
            for (TournamentRegistration r : registrationRepository.findByTournamentIdOrderByRegisteredAtAscIdAsc(t.getId())) {
                if (notificationRepository.existsByPlayerIdAndTournamentIdAndType(r.getPlayerId(), t.getId(), type)) {
                    continue;
                }
                try {
                    notificationRepository.saveAndFlush(build(r.getPlayerId(), t, type, now));
                    created++;
                } catch (DataIntegrityViolationException duplicate) {
                    // créée entre-temps : la contrainte d'unicité garantit l'absence de doublon
                }
            }
        }
        return created;
    }

    // ------------------------------------------------------------------------------------------ microservice Stream

    /**
     * Un joueur vient de lancer un direct : prévient les autres participants de ses tournois ouverts ou en cours, une seule
     * fois par direct (même si l'événement est livré deux fois ou s'ils partagent plusieurs tournois). Renvoie le nombre créé.
     */
    @Transactional
    public int streamStarted(StreamStartedEvent event) {
        Player streamer = playerRepository.findById(event.streamerId()).orElse(null);
        if (streamer == null) {
            return 0;   // compte jamais venu sur la plateforme de tournois : il n'a pas de tournoi
        }
        Map<String, Tournament> recipients = new LinkedHashMap<>();
        registrationRepository.findOthersInTournamentsOf(streamer.getId(), List.of(TournamentStatus.OPEN, TournamentStatus.IN_PROGRESS))
                .forEach(r -> recipients.putIfAbsent(r.getPlayerId(), r.getTournament()));
        int created = 0;
        for (Map.Entry<String, Tournament> r : recipients.entrySet()) {
            if (notificationRepository.existsByPlayerIdAndStreamId(r.getKey(), event.streamId())) {
                continue;
            }
            notificationRepository.save(Notification.builder().playerId(r.getKey()).streamId(event.streamId())
                    .type(NotificationType.STREAM_STARTED)
                    .title(shorten("🔴 " + streamer.getDisplayName() + " est en direct", 160))
                    .message(shorten("« " + event.title() + " » · participant du tournoi « " + r.getValue().getName() + " ».", 400))
                    .build());
            created++;
        }
        return created;
    }

    // ------------------------------------------------------------------------------------------ microservice Coaching
    /** Prévient le coach (réservation, annulation par le joueur) ou le joueur (le reste). Vrai si une alerte a été créée. */
    @Transactional
    public boolean coaching(String routingKey, CoachingEvent e) {
        NotificationType type = switch (routingKey) {
            case "coaching.booked" -> NotificationType.COACHING_BOOKED;
            case "coaching.confirmed" -> NotificationType.COACHING_CONFIRMED;
            case "coaching.completed" -> NotificationType.COACHING_COMPLETED;
            case "coaching.cancelled" -> "PLAYER".equals(e.cancelledBy())
                    ? NotificationType.COACHING_CANCELLED_BY_PLAYER : NotificationType.COACHING_CANCELLED;
            default -> null;   // événement que cette version ne connaît pas
        };
        if (type == null) {
            return false;
        }
        boolean toCoach = type == NotificationType.COACHING_BOOKED || type == NotificationType.COACHING_CANCELLED_BY_PLAYER;
        String recipient = toCoach ? e.coachId() : e.playerId();
        if (notificationRepository.existsByPlayerIdAndBookingIdAndType(recipient, e.bookingId(), type)) {
            return false;
        }
        String coach = nameOf(e.coachId(), "Ton coach");
        String player = nameOf(e.playerId(), "Un joueur");
        String reason = e.reason() == null || e.reason().isBlank() ? "" : " Motif : " + e.reason();
        String when = e.startAt() == null ? "" : " " + e.startAt().format(WHEN);
        String title = switch (type) {
            case COACHING_BOOKED -> "🎓 " + player + " a réservé une séance";
            case COACHING_CONFIRMED -> "✅ Séance de coaching confirmée";
            case COACHING_COMPLETED -> "🏁 Séance de coaching terminée";
            case COACHING_CANCELLED_BY_PLAYER -> "❌ " + player + " a annulé sa séance";
            default -> "❌ Séance de coaching annulée";
        };
        String message = switch (type) {
            case COACHING_BOOKED -> "« " + e.offerTitle() + " »," + when + ". À confirmer dès que le paiement est reçu.";
            case COACHING_CONFIRMED -> coach + " t'attend" + when + ".";
            case COACHING_COMPLETED -> "Ta séance avec " + coach + " est terminée. Retrouve-la dans tes réservations.";
            case COACHING_CANCELLED_BY_PLAYER -> "Le créneau est de nouveau libre." + reason;
            default -> "Ta séance avec " + coach + " n'aura pas lieu." + reason;
        };
        notificationRepository.save(Notification.builder().playerId(recipient).bookingId(e.bookingId()).type(type)
                .title(shorten(title, 160)).message(shorten(message, 400)).build());
        return true;
    }

    // ------------------------------------------------------------------------------------------ microservice Recrutement

    /** Prévient le recruteur (nouvelle candidature) ou le joueur (candidature acceptée). Vrai si une alerte a été créée. */
    @Transactional
    public boolean recruitment(String routingKey, RecruitmentEvent e) {
        NotificationType type = switch (routingKey) {
            case "application.submitted" -> NotificationType.APPLICATION_RECEIVED;
            case "offer.accepted" -> NotificationType.APPLICATION_ACCEPTED;
            default -> null;   // événement que cette version ne connaît pas
        };
        String recipient = type == NotificationType.APPLICATION_RECEIVED ? e.recruiterId() : e.playerId();
        if (type == null || recipient == null
                || notificationRepository.existsByPlayerIdAndApplicationIdAndType(recipient, e.applicationId(), type)) {
            return false;
        }
        boolean received = type == NotificationType.APPLICATION_RECEIVED;
        String title = received ? "📨 " + nameOf(e.playerId(), "Un joueur") + " a postulé" : "🎉 Candidature acceptée";
        String message = received
                ? "Nouvelle candidature pour « " + e.openingTitle() + " ». À toi de l'accepter ou de la refuser."
                : "Tu rejoins l'équipe pour « " + e.openingTitle() + " ». Tes séances de coaching sont maintenant à -20 %.";
        notificationRepository.save(Notification.builder().playerId(recipient).applicationId(e.applicationId()).type(type)
                .title(shorten(title, 160)).message(shorten(message, 400)).build());
        return true;
    }

    private String nameOf(String playerId, String otherwise) {
        return playerRepository.findById(playerId).map(Player::getDisplayName).orElse(otherwise);
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private Notification build(String playerId, Tournament t, NotificationType type, LocalDateTime now) {
        String when = t.getStartDate().format(WHEN);
        if (type == NotificationType.TOURNAMENT_STARTS_SOON) {
            long minutes = Math.max(1, Duration.between(now, t.getStartDate()).toMinutes());
            return Notification.builder().playerId(playerId).tournamentId(t.getId()).type(type)
                    .title("⏰ « " + t.getName() + " » va commencer")
                    .message("Le tournoi démarre dans " + (minutes < 60 ? minutes + " min" : "environ 1 h") + " (" + when + "). Préparez-vous !")
                    .build();
        }
        return Notification.builder().playerId(playerId).tournamentId(t.getId()).type(type)
                .title("🏆 « " + t.getName() + " » commence bientôt")
                .message("Le tournoi démarre " + when + ". N'oubliez pas d'être prêt.")
                .build();
    }

    // ------------------------------------------------------------------------------------------ lecture / lecture seule

    @Transactional(readOnly = true)
    public NotificationResponse.Page list(String playerId, int limit) {
        List<NotificationResponse> items = notificationRepository
                .findByPlayerIdOrderByCreatedAtDescIdDesc(playerId, PageRequest.of(0, Math.min(Math.max(limit, 1), 100)))
                .stream().map(NotificationResponse::from).toList();
        return new NotificationResponse.Page(notificationRepository.countByPlayerIdAndReadAtIsNull(playerId), items);
    }

    @Transactional
    public void markRead(String playerId, Long id) {
        notificationRepository.markRead(id, playerId, Instant.now());
    }

    @Transactional
    public void markAllRead(String playerId) {
        notificationRepository.markAllRead(playerId, Instant.now());
    }
}
