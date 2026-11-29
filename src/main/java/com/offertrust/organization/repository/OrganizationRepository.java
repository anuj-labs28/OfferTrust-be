package com.offertrust.organization.repository;

import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
    Optional<Organization> findByDomainIgnoreCase(String domain);
    boolean existsByDomainIgnoreCase(String domain);
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    List<Organization> findByStatus(OrganizationStatus status);
}
