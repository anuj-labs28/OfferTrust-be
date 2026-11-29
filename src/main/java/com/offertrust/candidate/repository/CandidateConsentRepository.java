package com.offertrust.candidate.repository;

import com.offertrust.candidate.domain.CandidateConsent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CandidateConsentRepository extends JpaRepository<CandidateConsent, Long> {
    Optional<CandidateConsent> findByCandidateIdAndOrganizationId(Long candidateId, Long organizationId);
    List<CandidateConsent> findByCandidateId(Long candidateId);
}
