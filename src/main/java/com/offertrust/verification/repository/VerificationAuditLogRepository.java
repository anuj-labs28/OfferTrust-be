package com.offertrust.verification.repository;

import com.offertrust.verification.domain.VerificationAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VerificationAuditLogRepository extends JpaRepository<VerificationAuditLog, Long> {
    List<VerificationAuditLog> findByTargetUserIdOrderByCreatedAtDesc(Long targetUserId);
    List<VerificationAuditLog> findByDocumentIdOrderByCreatedAtDesc(Long documentId);
}
