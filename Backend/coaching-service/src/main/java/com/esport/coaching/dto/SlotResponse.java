package com.esport.coaching.dto;

import com.esport.coaching.entity.AvailabilitySlot;

import java.time.LocalDateTime;

public record SlotResponse(
        Long id,
        String coachId,
        LocalDateTime startAt,
        LocalDateTime endAt,
        boolean booked
) {
    public static SlotResponse from(AvailabilitySlot s) {
        return new SlotResponse(s.getId(), s.getCoachId(), s.getStartAt(), s.getEndAt(), s.isBooked());
    }
}