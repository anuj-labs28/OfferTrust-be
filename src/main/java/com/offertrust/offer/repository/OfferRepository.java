package com.offertrust.offer.repository;

import com.offertrust.offer.domain.Offer;
import com.offertrust.offer.enums.OfferStatus;
import com.offertrust.offer.enums.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OfferRepository extends JpaRepository<Offer, Long> {
    Optional<Offer> findByOfferCodeIgnoreCase(String offerCode);
    List<Offer> findByCandidateIdOrderByCreatedAtDesc(Long candidateId);
    List<Offer> findByOrganizationIdOrderByCreatedAtDesc(Long organizationId);
    List<Offer> findByIssuedByHrIdOrderByCreatedAtDesc(Long issuedByHrId);
    List<Offer> findByOrganizationIdAndCandidateSubmittedTrueOrderByCreatedAtDesc(Long organizationId);
    List<Offer> findByVerificationStatusOrderByCreatedAtDesc(VerificationStatus status);
    List<Offer> findByDocumentHash(String documentHash);
    boolean existsByCandidateIdAndOrganizationIdAndRoleTitleIgnoreCaseAndVerificationStatusNot(
            Long candidateId, Long organizationId, String roleTitle, VerificationStatus excludedStatus);
    long countByCandidateIdAndVerificationStatus(Long candidateId, VerificationStatus status);
    long countByVerificationStatus(VerificationStatus status);
    long countByOfferStatus(OfferStatus status);
}
