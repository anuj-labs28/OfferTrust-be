package com.offertrust.fraud.repository;

import com.offertrust.fraud.domain.FraudReport;
import com.offertrust.fraud.enums.FraudReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FraudReportRepository extends JpaRepository<FraudReport, Long> {
    List<FraudReport> findByStatusOrderByCreatedAtDesc(FraudReportStatus status);
    List<FraudReport> findByReportedByIdOrderByCreatedAtDesc(Long userId);
    List<FraudReport> findAllByOrderByCreatedAtDesc();
}
