package com.esport.coaching.service;

import com.esport.coaching.client.ApplicationSummary;
import com.esport.coaching.client.RecruitmentClient;
import com.esport.coaching.client.WalletClient;
import com.esport.coaching.client.WalletResponse;
import com.esport.coaching.config.BookingRules;
import com.esport.coaching.dto.BookingRequest;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.entity.AvailabilitySlot;
import com.esport.coaching.entity.Booking;
import com.esport.coaching.entity.BookingStatus;
import com.esport.coaching.entity.CoachingOffer;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.notification.PaymentConfirmedEvent;
import com.esport.coaching.payment.SimulatedPaymentService;
import com.esport.coaching.repository.AvailabilitySlotRepository;
import com.esport.coaching.repository.BookingRepository;
import com.esport.coaching.repository.OrganizationMembershipRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Réservation avec et sans wallet-service (profil "platform"). */
@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final BookingRequest REQUEST = new BookingRequest(1L, 2L);

    @Mock BookingRepository bookings;
    @Mock AvailabilitySlotRepository slots;
    @Mock OfferService offers;
    @Mock AvailabilityService availabilities;
    @Mock WalletClient wallet;
    @Mock RecruitmentClient recruitment;
    @Mock OrganizationMembershipRepository memberships;
    @Mock ApplicationEventPublisher events;

    private final AvailabilitySlot slot = AvailabilitySlot.builder().id(2L).coachId("coach")
            .startAt(LocalDateTime.now().plusDays(1)).endAt(LocalDateTime.now().plusDays(1).plusHours(1)).build();

    @BeforeEach
    void setUp() {
        lenient().when(offers.find(1L)).thenReturn(CoachingOffer.builder().id(1L).coachId("coach").gameId(1L)
                .title("Aim").price(new BigDecimal("30.00")).durationMinutes(60).active(true).build());
        lenient().when(availabilities.find(2L)).thenReturn(slot);
        lenient().when(bookings.save(any())).thenAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setId(9L);
            return b;
        });
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    private void login(Object playerNumber) {
        var jwt = Jwt.withTokenValue("t").header("alg", "none").subject("player");
        if (playerNumber != null) jwt.claim("player_id", playerNumber);
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt.build()));
    }

    private BookingService service(boolean walletRequired) {
        return new BookingService(bookings, slots, offers, availabilities, new SimulatedPaymentService(), wallet,
                recruitment, memberships, new BookingRules(walletRequired), events);
    }

    @Test
    @DisplayName("sans wallet-service : un compte sans numéro de joueur peut réserver, au prix normal")
    void withoutWallet() {
        login(null);
        BookingResponse booking = service(false).book("player", REQUEST);
        assertThat(booking.price()).isEqualByComparingTo("30.00");
        assertThat(booking.simulatedPayment()).isTrue();
        assertThat(slot.isBooked()).isTrue();
        verifyNoInteractions(wallet);
    }

    @Test
    @DisplayName("candidature acceptée chez recruitment, ou copie locale si recruitment est arrêté : 20 % de réduction")
    void organizationMembersGetTheDiscount() {
        login(null);
        when(recruitment.findByPlayer("player")).thenReturn(
                List.of(new ApplicationSummary(1L, 1L, "player", "ACCEPTED")), List.of(),
                List.of(new ApplicationSummary(1L, 1L, "player", "PENDING")));
        when(memberships.existsByPlayerId("player")).thenReturn(false, true, false);
        for (String price : new String[]{"24.00", "24.00", "30.00"}) {
            slot.setBooked(false);
            assertThat(service(false).book("player", REQUEST).price()).isEqualByComparingTo(price);
        }
    }

    @Test
    @DisplayName("sans numéro de joueur : le portefeuille est celui du compte Keycloak")
    void walletOfTheKeycloakAccount() {
        login(null);
        when(wallet.getByPlayer("player")).thenReturn(new WalletResponse(1L, "player", 100), new WalletResponse(1L, "player", 500));
        assertThatThrownBy(() -> service(true).book("player", REQUEST)).isInstanceOf(BusinessException.class)
                .hasMessage("Solde insuffisant : 100 coins, 300 requis");
        verify(bookings, never()).save(any());
        assertThat(service(true).book("player", REQUEST).id()).isEqualTo(9L);
    }

    @Test
    @DisplayName("avec wallet-service (défaut) : solde insuffisant → refus, le créneau reste libre")
    void walletBalanceIsChecked() {
        login(7L);
        when(recruitment.findByPlayer("7")).thenReturn(List.of());
        when(wallet.getByPlayer("7")).thenReturn(new WalletResponse(1L, "7", 299), new WalletResponse(1L, "7", 300));
        assertThatThrownBy(() -> service(true).book("player", REQUEST)).hasMessageContaining("Solde insuffisant");
        assertThat(slot.isBooked()).isFalse();
        assertThat(service(true).book("player", REQUEST).id()).isEqualTo(9L);
    }

    @Test
    @DisplayName("compte supprimé : séances à venir annulées, créneaux libérés, l'autre personne prévenue")
    void deletedAccount() {
        slot.setBooked(true);
        Booking asPlayer = Booking.builder().id(1L).slotId(2L).coachId("coach").playerId("gone").status(BookingStatus.CONFIRMED).build();
        Booking asCoach = Booking.builder().id(2L).slotId(3L).coachId("gone").playerId("player").build();
        when(bookings.findUpcomingOf(eq("gone"), any(), any())).thenReturn(List.of(asPlayer, asCoach), List.of());
        when(slots.findById(2L)).thenReturn(Optional.of(slot));

        assertThat(service(true).accountDeleted("gone")).isEqualTo(2);
        assertThat(asPlayer.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(asPlayer.getCancelledBy()).isEqualTo("PLAYER");   // le coach est prévenu
        assertThat(asCoach.getCancelledBy()).isEqualTo("COACH");     // le joueur est prévenu
        assertThat(slot.isBooked()).isFalse();
        verify(offers).deactivateAllOf("gone");
        verify(events, times(2)).publishEvent(any(Object.class));

        assertThat(service(true).accountDeleted("gone")).isZero();   // message reçu deux fois
        verify(events, times(2)).publishEvent(any(Object.class));
    }

    @Test
    @DisplayName("paiement accepté : l'e-mail de confirmation est demandé avec l'adresse et le nom du jeton ; carte refusée : rien")
    void paymentAsksForTheConfirmationEmail() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(Jwt.withTokenValue("t").header("alg", "none")
                .subject("player").claim("email", "yacine@example.com").claim("preferred_username", "player").build()));
        Booking booking = Booking.builder().id(9L).slotId(2L).coachId("coach").playerId("player").offer(offers.find(1L))
                .price(new BigDecimal("30.00")).startAt(slot.getStartAt()).paymentId(SimulatedPaymentService.PREFIX + "1").build();
        when(bookings.findById(9L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service(false).pay("player", 9L, "pm_card_chargeDeclined")).isInstanceOf(BusinessException.class);
        verify(events, never()).publishEvent(any(Object.class));

        service(false).pay("player", 9L, "pm_card_visa");
        verify(events).publishEvent((Object) new PaymentConfirmedEvent(9L, "yacine@example.com", "player", "Aim",
                new BigDecimal("30.00"), slot.getStartAt()));
    }
}
