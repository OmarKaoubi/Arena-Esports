package com.gaming.stream.repository;

import com.gaming.stream.entity.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByStreamIdAndDeletedAtIsNullAndIdLessThanOrderByIdDesc(UUID streamId, Long before, Limit limit);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ChatMessage m set m.senderName = :name where m.senderId = :id")
    void renameSender(@Param("id") UUID senderId, @Param("name") String name);
}
