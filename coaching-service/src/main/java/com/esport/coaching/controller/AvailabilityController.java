package com.esport.coaching.controller;

import com.esport.coaching.dto.SlotRequest;
import com.esport.coaching.dto.SlotResponse;
import com.esport.coaching.service.AvailabilityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coaching")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    // POST /api/coaching/availabilities  → le coach publie un créneau
    @PostMapping("/availabilities")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotResponse create(@RequestHeader("X-User-Id") String coachId,
                               @Valid @RequestBody SlotRequest req) {
        return availabilityService.create(coachId, req);
    }

    // DELETE /api/coaching/availabilities/3  → le coach supprime un créneau
    @DeleteMapping("/availabilities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader("X-User-Id") String coachId,
                       @PathVariable Long id) {
        availabilityService.delete(coachId, id);
    }

    // GET /api/coaching/coaches/coach-1/slots  → créneaux libres d'un coach (public)
    @GetMapping("/coaches/{coachId}/slots")
    public List<SlotResponse> freeSlots(@PathVariable String coachId) {
        return availabilityService.freeSlots(coachId);
    }
}