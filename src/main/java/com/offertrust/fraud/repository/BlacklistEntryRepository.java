package com.offertrust.fraud.repository;

import com.offertrust.fraud.domain.BlacklistEntry;
import com.offertrust.fraud.enums.BlacklistTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BlacklistEntryRepository extends JpaRepository<BlacklistEntry, Long> {
    List<BlacklistEntry> findByActiveTrueOrderByCreatedAtDesc();
    Optional<BlacklistEntry> findByTargetTypeAndTargetEntityIdAndActiveTrue(BlacklistTargetType targetType, Long targetEntityId);
    boolean existsByTargetTypeAndTargetEntityIdAndActiveTrue(BlacklistTargetType targetType, Long targetEntityId);
}
