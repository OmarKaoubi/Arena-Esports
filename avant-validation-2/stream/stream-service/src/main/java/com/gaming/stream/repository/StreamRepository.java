package com.gaming.stream.repository;

import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.RecordingState;
import com.gaming.stream.enums.StreamStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StreamRepository extends JpaRepository<StreamSession, UUID>, JpaSpecificationExecutor<StreamSession> {

    Optional<StreamSession> findByIdAndDeletedAtIsNull(UUID id);

    Page<StreamSession> findByStreamerIdAndDeletedAtIsNull(UUID streamerId, Pageable pageable);

    boolean existsByStreamerIdAndStatus(UUID streamerId, StreamStatus status);

    List<StreamSession> findByStatusAndDeletedAtIsNull(StreamStatus status);

    boolean existsByStreamerIdAndStatusAndIdNot(UUID streamerId, StreamStatus status, UUID id);

    List<StreamSession> findByStreamerIdAndStatus(UUID streamerId, StreamStatus status);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update StreamSession s set s.streamerName = :name where s.streamerId = :id")
    void renameStreamer(@Param("id") UUID streamerId, @Param("name") String name);

    List<StreamSession> findByPlatformAndStatus(Platform platform, StreamStatus status);

    List<StreamSession> findByRecordingStateAndEndedAtBefore(RecordingState state, Instant before);

    /** Media events for one stream may arrive together, so they take turns. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StreamSession s where s.id = :id")
    Optional<StreamSession> findLocked(@Param("id") UUID id);
}
