package com.esport.recruitment_service.repository;

import com.esport.recruitment_service.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByOpeningId(Long openingId);

    List<Application> findByPlayerId(Long playerId);

    boolean existsByOpeningIdAndPlayerId(Long openingId, Long playerId);

    void deleteByOpeningId(Long openingId);
}
