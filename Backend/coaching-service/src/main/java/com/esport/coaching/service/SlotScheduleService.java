package com.esport.coaching.service;

import com.esport.coaching.dto.SlotResponse;
import com.esport.coaching.entity.AvailabilitySlot;
import com.esport.coaching.repository.AvailabilitySlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Planning public d'un coach : TOUS ses créneaux à venir, libres ET occupés (sans info sur le joueur). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SlotScheduleService {

    private final AvailabilitySlotRepository slotRepository;

    public List<SlotResponse> upcomingSlots(String coachId) {
        LocalDateTime now = LocalDateTime.now();
        return slotRepository.findAll().stream()
                .filter(s -> coachId.equals(s.getCoachId()))
                .filter(s -> s.getStartAt().isAfter(now))                  // seulement les créneaux à venir
                .sorted(Comparator.comparing(AvailabilitySlot::getStartAt))
                .map(SlotResponse::from)                                    // contient "booked" (true / false)
                .toList();
    }
}