package com.esport.coaching.repository;

import com.esport.coaching.entity.AvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {

    List<AvailabilitySlot> findByCoachIdAndBookedFalseAndStartAtAfterOrderByStartAt(String coachId, LocalDateTime now);
}