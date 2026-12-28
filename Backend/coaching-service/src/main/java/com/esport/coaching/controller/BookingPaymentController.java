package com.esport.coaching.controller;

import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.dto.PayRequest;
import com.esport.coaching.security.CurrentUser;
import com.esport.coaching.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** 💳 Paiement Stripe d'une réservation (mode test). */
@RestController
@RequestMapping("/api/coaching/bookings")
public class BookingPaymentController {

    private final BookingService bookingService;

    public BookingPaymentController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** 🔐 PLAYER : payer SA réservation. */
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('PLAYER')")
    public BookingResponse pay(@PathVariable Long id, @Valid @RequestBody PayRequest request) {
        return bookingService.pay(CurrentUser.id(), id, request.paymentMethod());
    }
}