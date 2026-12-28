package com.esport.coaching.service;

import com.esport.coaching.dto.SlotRequest;
import com.esport.coaching.dto.SlotResponse;
import com.esport.coaching.entity.AvailabilitySlot;
import com.esport.coaching.exception.BusinessException;
import com.esport.coaching.exception.ForbiddenActionException;
import com.esport.coaching.exception.ResourceNotFoundException;
import com.esport.coaching.repository.AvailabilitySlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AvailabilityService {

    private final AvailabilitySlotRepository slotRepository;

    // Le coach publie un créneau
    public SlotResponse create(String coachId, SlotRequest req) {
        if (!req.endAt().isAfter(req.startAt()))
            throw new BusinessException("La fin du créneau doit être après le début");
        if (slotRepository.existsOverlap(coachId, req.startAt(), req.endAt()))
            throw new BusinessException("Ce créneau chevauche un créneau existant");

        AvailabilitySlot slot = AvailabilitySlot.builder()
                .coachId(coachId)
                .startAt(req.startAt())
                .endAt(req.endAt())
                .build();
        return SlotResponse.from(slotRepository.save(slot));
    }

    // Le coach supprime un de ses créneaux (s'il n'est pas réservé)
    public void delete(String coachId, Long slotId) {
        AvailabilitySlot slot = find(slotId);
        if (!slot.getCoachId().equals(coachId))
            throw new ForbiddenActionException("Ce créneau ne vous appartient pas");
        if (slot.isBooked())
            throw new BusinessException("Créneau déjà réservé : annulez la réservation d'abord");
        slotRepository.delete(slot);
    }

    // Les créneaux libres et futurs d'un coach (visible par tous)
    @Transactional(readOnly = true)
    public List<SlotResponse> freeSlots(String coachId) {
        return slotRepository
                .findByCoachIdAndBookedFalseAndStartAtAfterOrderByStartAt(coachId, LocalDateTime.now())
                .stream()
                .map(SlotResponse::from)
                .toList();
    }

    public AvailabilitySlot find(Long id) {
        return slotRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Créneau", id));
    }
}