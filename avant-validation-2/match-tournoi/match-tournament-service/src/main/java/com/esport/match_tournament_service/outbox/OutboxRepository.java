package com.esport.match_tournament_service.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findBySentAtIsNullOrderByIdAsc(Pageable pageable);

    long countBySentAtIsNull();

    @Transactional
    @Modifying
    @Query("update OutboxEvent e set e.sentAt = :at where e.id = :id")
    int markSent(Long id, LocalDateTime at);

    @Transactional
    @Modifying
    @Query("delete from OutboxEvent e where e.sentAt is not null and e.sentAt < :before")
    int deleteSentBefore(LocalDateTime before);
}
