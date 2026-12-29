package com.esport.rating_service.repository;

import com.esport.rating_service.entity.ProcessedMatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedMatchRepository extends JpaRepository<ProcessedMatch, Long> {
}
