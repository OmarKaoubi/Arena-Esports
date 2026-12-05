package com.esport.coaching.controller;

import com.esport.coaching.dto.BookingRequest;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.dto.CancelRequest;
import com.esport.coaching.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coaching/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    // POST /api/coaching/bookings  → le joueur réserve (PENDING)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@RequestHeader("X-User-Id") String playerId,
                                @Valid @RequestBody BookingRequest req) {
        return bookingService.book(playerId, req);
    }

    // GET /api/coaching/bookings/me  → mes réservations (joueur)
    @GetMapping("/me")
    public List<BookingResponse> myBookings(@RequestHeader("X-User-Id") String playerId) {
        return bookingService.forPlayer(playerId);
    }

    // GET /api/coaching/bookings/coach  → les réservations reçues (coach)
    @GetMapping("/coach")
    public List<BookingResponse> coachBookings(@RequestHeader("X-User-Id") String coachId) {
        return bookingService.forCoach(coachId);
    }

    // GET /api/coaching/bookings/5  → détail (joueur ou coach concerné)
    @GetMapping("/{id}")
    public BookingResponse get(@RequestHeader("X-User-Id") String userId,
                               @PathVariable Long id) {
        return bookingService.getById(userId, id);
    }

    // PATCH /api/coaching/bookings/5/confirm  → PENDING → CONFIRMED (coach)
    @PatchMapping("/{id}/confirm")
    public BookingResponse confirm(@RequestHeader("X-User-Id") String coachId,
                                   @PathVariable Long id) {
        return bookingService.confirm(coachId, id);
    }

    // PATCH /api/coaching/bookings/5/complete  → CONFIRMED → COMPLETED (coach)
    @PatchMapping("/{id}/complete")
    public BookingResponse complete(@RequestHeader("X-User-Id") String coachId,
                                    @PathVariable Long id) {
        return bookingService.complete(coachId, id);
    }

    // PATCH /api/coaching/bookings/5/cancel  → CANCELLED (joueur ou coach)
    @PatchMapping("/{id}/cancel")
    public BookingResponse cancel(@RequestHeader("X-User-Id") String userId,
                                  @PathVariable Long id,
                                  @RequestBody(required = false) CancelRequest req) {
        return bookingService.cancel(userId, id, req == null ? null : req.reason());
    }
}