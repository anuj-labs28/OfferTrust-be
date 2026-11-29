package com.offertrust.verification.repository;

import com.offertrust.verification.domain.VerificationDocument;
import com.offertrust.verification.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VerificationDocumentRepository extends JpaRepository<VerificationDocument, Long> {
    List<VerificationDocument> findByOwnerUserIdAndCurrentVersionTrueOrderByDocumentTypeAsc(Long ownerUserId);
    List<VerificationDocument> findByOwnerUserIdAndDocumentTypeOrderByVersionNumberDesc(Long ownerUserId, DocumentType documentType);
    List<VerificationDocument> findByOwnerUserIdOrderByCreatedAtDesc(Long ownerUserId);
    Optional<VerificationDocument> findTopByOwnerUserIdAndDocumentTypeOrderByVersionNumberDesc(Long ownerUserId, DocumentType documentType);
    List<VerificationDocument> findBySha256HashAndOwnerUserIdNot(String sha256Hash, Long ownerUserId);
}
