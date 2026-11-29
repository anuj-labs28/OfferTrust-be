package com.offertrust.organization.repository;

import com.offertrust.organization.domain.HrProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HrProfileRepository extends JpaRepository<HrProfile, Long> {
    Optional<HrProfile> findByUserId(Long userId);
    List<HrProfile> findByOrganizationId(Long organizationId);
}
