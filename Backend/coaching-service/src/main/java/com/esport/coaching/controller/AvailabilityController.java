package com.esport.coaching.controller;

import com.esport.coaching.dto.SlotRequest;
import com.esport.coaching.dto.SlotResponse;
import com.esport.coaching.security.CurrentUser;
import com.esport.coaching.service.AvailabilityService;
import com.esport.coaching.service.SlotScheduleService;   // ⬇️ NOUVEAU
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coaching")
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;
    private final SlotScheduleService slotScheduleService;   // ⬇️ NOUVEAU

    // POST /api/coaching/availabilities → COACH publie un créneau
    @PostMapping("/availabilities")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('COACH')")
    public SlotResponse create(@Valid @RequestBody SlotRequest req) {
        return availabilityService.create(CurrentUser.id(), req);
    }

    // DELETE /api/coaching/availabilities/3 → COACH supprime un de ses créneaux
    @DeleteMapping("/availabilities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('COACH')")
    public void delete(@PathVariable Long id) {
        availabilityService.delete(CurrentUser.id(), id);
    }

    // GET /api/coaching/coaches/{coachId}/slots → public (visiteur) : créneaux LIBRES seulement
    @GetMapping("/coaches/{coachId}/slots")
    public List<SlotResponse> freeSlots(@PathVariable String coachId) {
        return availabilityService.freeSlots(coachId);
    }

    // ⬇️ NOUVEAU — GET /api/coaching/coaches/{coachId}/schedule → TOUS les créneaux à venir (libres + occupés)
    @GetMapping("/coaches/{coachId}/schedule")
    public List<SlotResponse> schedule(@PathVariable String coachId) {
        return slotScheduleService.upcomingSlots(coachId);
    }
}