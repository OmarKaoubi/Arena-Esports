package com.esport.coaching.service;

import com.esport.coaching.dto.SlotResponse;
import com.esport.coaching.entity.AvailabilitySlot;
import com.esport.coaching.repository.AvailabilitySlotRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SlotScheduleServiceTest {

    private static AvailabilitySlot slot(long id, String coach, int days, boolean booked) {
        LocalDateTime start = LocalDateTime.now().plusDays(days);
        return AvailabilitySlot.builder().id(id).coachId(coach).startAt(start).endAt(start.plusHours(1)).booked(booked).build();
    }

    @Test
    @DisplayName("planning : créneaux à venir de ce coach, libres et occupés, dans l'ordre")
    void upcomingSlotsOfTheCoach() {
        AvailabilitySlotRepository slots = mock(AvailabilitySlotRepository.class);
        when(slots.findAll()).thenReturn(List.of(slot(1, "coach", 3, false), slot(2, "coach", 1, true),
                slot(3, "coach", -1, true), slot(4, "autre", 1, false)));

        List<SlotResponse> schedule = new SlotScheduleService(slots).upcomingSlots("coach");

        assertThat(schedule).extracting(SlotResponse::id).containsExactly(2L, 1L);
        assertThat(schedule).extracting(SlotResponse::booked).containsExactly(true, false);
    }
}
