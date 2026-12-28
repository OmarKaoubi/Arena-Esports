package com.esport.coaching.repository;

import com.esport.coaching.entity.OrganizationMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationMembershipRepository extends JpaRepository<OrganizationMembership, Long> {

    boolean existsByPlayerNumber(Long playerNumber);

    Optional<OrganizationMembership> findByPlayerNumber(Long playerNumber);
}