package com.gaming.stream.repository;

import com.gaming.stream.entity.ChatMessage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByStreamIdAndDeletedAtIsNullAndIdLessThanOrderByIdDesc(UUID streamId, Long before, Limit limit);
}
