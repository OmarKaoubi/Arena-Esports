package com.esport.coaching.repository;

import com.esport.coaching.entity.AvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {

    List<AvailabilitySlot> findByCoachIdAndBookedFalseAndStartAtAfterOrderByStartAt(String coachId, LocalDateTime now);

    @Query("""
           SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
           FROM AvailabilitySlot s
           WHERE s.coachId = :coachId
             AND s.startAt < :endAt
             AND s.endAt > :startAt
           """)
    boolean existsOverlap(@Param("coachId") String coachId,
                          @Param("startAt") LocalDateTime startAt,
                          @Param("endAt") LocalDateTime endAt);
}