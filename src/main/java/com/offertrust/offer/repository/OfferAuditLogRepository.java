package com.offertrust.offer.repository;

import com.offertrust.offer.domain.OfferAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfferAuditLogRepository extends JpaRepository<OfferAuditLog, Long> {
    List<OfferAuditLog> findByOfferIdOrderByCreatedAtDesc(Long offerId);
}
