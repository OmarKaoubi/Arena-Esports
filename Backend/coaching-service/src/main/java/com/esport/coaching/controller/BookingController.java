package com.esport.coaching.controller;

import com.esport.coaching.dto.BookingRequest;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.dto.CancelRequest;
import com.esport.coaching.security.CurrentUser;
import com.esport.coaching.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coaching/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    // POST → PLAYER réserve (PENDING)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLAYER')")
    public BookingResponse book(@Valid @RequestBody BookingRequest req) {
        return bookingService.book(CurrentUser.id(), req);
    }

    // GET /me → PLAYER : mes réservations
    @GetMapping("/me")
    @PreAuthorize("hasRole('PLAYER')")
    public List<BookingResponse> myBookings() {
        return bookingService.forPlayer(CurrentUser.id());
    }

    // GET /coach → COACH : les réservations reçues
    @GetMapping("/coach")
    @PreAuthorize("hasRole('COACH')")
    public List<BookingResponse> coachBookings() {
        return bookingService.forCoach(CurrentUser.id());
    }

    // GET /5 → joueur ou coach concerné (vérifié dans le service)
    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return bookingService.getById(CurrentUser.id(), id);
    }

    // PATCH /5/confirm → COACH : PENDING → CONFIRMED
    @PatchMapping("/{id}/confirm")
    @PreAuthorize("hasRole('COACH')")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(CurrentUser.id(), id);
    }

    // PATCH /5/complete → COACH : CONFIRMED → COMPLETED
    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('COACH')")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(CurrentUser.id(), id);
    }

    // PATCH /5/cancel → joueur OU coach concerné
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id,
                                  @RequestBody(required = false) CancelRequest req) {
        return bookingService.cancel(CurrentUser.id(), id, req == null ? null : req.reason());
    }
}