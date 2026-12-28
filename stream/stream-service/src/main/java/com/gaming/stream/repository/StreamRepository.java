package com.gaming.stream.repository;

import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StreamRepository extends JpaRepository<StreamSession, UUID>, JpaSpecificationExecutor<StreamSession> {

    Optional<StreamSession> findByIdAndDeletedAtIsNull(UUID id);

    Page<StreamSession> findByStreamerIdAndDeletedAtIsNull(UUID streamerId, Pageable pageable);

    boolean existsByStreamerIdAndStatus(UUID streamerId, StreamStatus status);

    List<StreamSession> findByStatusAndDeletedAtIsNull(StreamStatus status);
}
