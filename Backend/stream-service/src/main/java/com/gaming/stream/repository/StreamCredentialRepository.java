package com.gaming.stream.repository;

import com.gaming.stream.entity.StreamCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StreamCredentialRepository extends JpaRepository<StreamCredential, UUID> {

    void deleteByOwnerId(UUID ownerId);
}
