package com.offertrust.fraud.repository;

import com.offertrust.fraud.domain.Appeal;
import com.offertrust.fraud.enums.AppealStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppealRepository extends JpaRepository<Appeal, Long> {
    List<Appeal> findByStatusOrderByCreatedAtDesc(AppealStatus status);
    List<Appeal> findBySubmittedByIdOrderByCreatedAtDesc(Long userId);
}
