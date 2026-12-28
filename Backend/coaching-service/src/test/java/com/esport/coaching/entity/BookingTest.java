package com.esport.coaching.entity;

import com.esport.coaching.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests unitaires purs (sans Spring) de la machine à états :
 * PENDING → CONFIRMED → COMPLETED, et CANCELLED.
 */
class BookingTest {

    private Booking booking;
    private LocalDateTime start;

    @BeforeEach
    void setUp() {
        start = LocalDateTime.now().plusDays(1);
        booking = new Booking();
        booking.setStartAt(start);
        booking.setEndAt(start.plusHours(1));
        booking.setStatus(BookingStatus.PENDING);
        booking.setPaymentStatus(PaymentStatus.UNPAID);
    }

    @Test
    @DisplayName("confirm : PENDING + PAID → CONFIRMED")
    void confirm_whenPendingAndPaid_becomesConfirmed() {
        booking.setPaymentStatus(PaymentStatus.PAID);
        booking.confirm();
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("confirm : refusé si la séance n'est pas payée")
    void confirm_whenUnpaid_throws() {
        assertThatThrownBy(() -> booking.confirm())
                .isInstanceOf(BusinessException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    @DisplayName("complete : CONFIRMED et séance commencée → COMPLETED")
    void complete_whenConfirmedAndStarted_becomesCompleted() {
        booking.setPaymentStatus(PaymentStatus.PAID);
        booking.confirm();
        booking.complete(start.plusMinutes(30));
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.COMPLETED);
    }

    @Test
    @DisplayName("complete : refusé si la séance n'a pas encore commencé")
    void complete_beforeStart_throws() {
        booking.setPaymentStatus(PaymentStatus.PAID);
        booking.confirm();
        assertThatThrownBy(() -> booking.complete(start.minusHours(1)))
                .isInstanceOf(BusinessException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("complete : refusé si la réservation est encore PENDING")
    void complete_whenPending_throws() {
        assertThatThrownBy(() -> booking.complete(start.plusMinutes(30)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("cancel : PENDING → CANCELLED avec raison")
    void cancel_whenPending_becomesCancelled() {
        booking.cancel("PLAYER", "Empêchement");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getCancelReason()).isEqualTo("Empêchement");
    }

    @Test
    @DisplayName("cancel : refusé si déjà COMPLETED")
    void cancel_whenCompleted_throws() {
        booking.setPaymentStatus(PaymentStatus.PAID);
        booking.confirm();
        booking.complete(start.plusMinutes(30));
        assertThatThrownBy(() -> booking.cancel("PLAYER", "Trop tard"))
                .isInstanceOf(BusinessException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.COMPLETED);
    }
}