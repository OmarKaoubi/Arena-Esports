package com.esport.coaching.controller;

import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.dto.PayRequest;
import com.esport.coaching.dto.PaymentIntentResponse;   // ⬇️ NOUVEAU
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

    /** 🔐 PLAYER : payer SA réservation côté serveur (tests Postman avec "pm_card_visa"). */
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('PLAYER')")
    public BookingResponse pay(@PathVariable Long id, @Valid @RequestBody PayRequest request) {
        return bookingService.pay(CurrentUser.id(), id, request.paymentMethod());
    }

    // ⬇️ NOUVEAU — 1) le front récupère le secret pour afficher le formulaire Stripe
    /** 🔐 PLAYER : secret de paiement Stripe de SA réservation. */
    @GetMapping("/{id}/payment-intent")
    @PreAuthorize("hasRole('PLAYER')")
    public PaymentIntentResponse paymentIntent(@PathVariable Long id) {
        return new PaymentIntentResponse(bookingService.clientSecret(CurrentUser.id(), id));
    }

    // ⬇️ NOUVEAU — 2) après la saisie de la carte, le backend vérifie le statut chez Stripe
    /** 🔐 PLAYER : synchronise le statut de paiement avec Stripe. */
    @PostMapping("/{id}/pay/sync")
    @PreAuthorize("hasRole('PLAYER')")
    public BookingResponse syncPayment(@PathVariable Long id) {
        return bookingService.syncPayment(CurrentUser.id(), id);
    }
}