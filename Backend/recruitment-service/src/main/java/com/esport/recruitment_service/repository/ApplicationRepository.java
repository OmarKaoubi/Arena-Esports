package com.esport.recruitment_service.repository;

import com.esport.recruitment_service.entity.Application;
import com.esport.recruitment_service.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByOpeningId(Long openingId);

    List<Application> findByPlayerId(String playerId);

    List<Application> findByPlayerIdAndStatus(String playerId, ApplicationStatus status);

    boolean existsByOpeningIdAndPlayerId(Long openingId, String playerId);

    void deleteByOpeningId(Long openingId);
}
