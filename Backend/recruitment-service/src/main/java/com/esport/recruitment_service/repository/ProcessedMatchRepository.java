package com.esport.recruitment_service.repository;

import com.esport.recruitment_service.entity.ProcessedMatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedMatchRepository extends JpaRepository<ProcessedMatch, Long> {
}
