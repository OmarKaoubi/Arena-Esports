package com.gaming.stream.repository;

import com.gaming.stream.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();

    @Transactional
    @Modifying
    @Query("update OutboxEvent e set e.publishedAt = :at where e.id = :id")
    void markPublished(@Param("id") UUID id, @Param("at") Instant at);
}
