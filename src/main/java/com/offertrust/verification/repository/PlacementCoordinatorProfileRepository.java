package com.offertrust.verification.repository;

import com.offertrust.verification.domain.PlacementCoordinatorProfile;
import com.offertrust.verification.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementCoordinatorProfileRepository extends JpaRepository<PlacementCoordinatorProfile, Long> {
    Optional<PlacementCoordinatorProfile> findByUserId(Long userId);
    List<PlacementCoordinatorProfile> findByApplicationStatusOrderByCreatedAtDesc(ApplicationStatus status);
}
