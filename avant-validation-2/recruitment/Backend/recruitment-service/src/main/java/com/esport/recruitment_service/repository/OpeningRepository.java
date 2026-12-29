package com.esport.recruitment_service.repository;

import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.enums.OpeningStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OpeningRepository extends JpaRepository<Opening, Long> {

    List<Opening> findByGameId(Long gameId);

    List<Opening> findByStatus(OpeningStatus status);

    List<Opening> findByOrganizationId(Long organizationId);

    List<Opening> findByRecruiterIdAndStatus(String recruiterId, OpeningStatus status);

    List<Opening> findByGameIdAndStatus(Long gameId, OpeningStatus status);
}
