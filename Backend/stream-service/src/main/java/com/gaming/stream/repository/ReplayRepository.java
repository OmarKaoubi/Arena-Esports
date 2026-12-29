package com.gaming.stream.repository;

import com.gaming.stream.entity.Replay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReplayRepository extends JpaRepository<Replay, UUID> {

    List<Replay> findByStreamIdOrderByCreatedAtDesc(UUID streamId);
}
