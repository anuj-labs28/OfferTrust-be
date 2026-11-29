package com.offertrust.organization.service.impl;

import com.offertrust.core.exception.DuplicateResourceException;
import com.offertrust.core.exception.ForbiddenException;
import com.offertrust.core.exception.ResourceNotFoundException;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.dto.OrganizationRequest;
import com.offertrust.organization.dto.OrganizationResponse;
import com.offertrust.organization.dto.VerifyOrganizationRequest;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.HrProfileRepository;
import com.offertrust.organization.repository.OrganizationRepository;
import com.offertrust.organization.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final HrProfileRepository hrProfileRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public OrganizationResponse registerOrganization(OrganizationRequest request) {
        if (organizationRepository.existsByDomainIgnoreCase(request.getDomain())) {
            throw new DuplicateResourceException("Organization with this domain already exists");
        }
        if (organizationRepository.existsByRegistrationNumberIgnoreCase(request.getRegistrationNumber())) {
            throw new DuplicateResourceException("Organization with this registration number already exists");
        }

        Organization org = Organization.builder()
                .name(request.getName().trim())
                .domain(request.getDomain().trim().toLowerCase())
                .registrationNumber(request.getRegistrationNumber().trim().toUpperCase())
                .industry(request.getIndustry())
                .website(request.getWebsite())
                .companyPan(request.getCompanyPan())
                .gstNumber(request.getGstNumber())
                .registeredAddress(request.getRegisteredAddress())
                .status(OrganizationStatus.PENDING)
                .build();

        return toResponse(organizationRepository.save(org));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizationResponse> getVerifiedOrganizations() {
        return organizationRepository.findByStatus(OrganizationStatus.VERIFIED)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizationResponse> getAllOrganizations() {
        return organizationRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrganizationResponse verifyOrganization(Long orgId, VerifyOrganizationRequest request, Long adminUserId) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        org.setStatus(request.getStatus());
        org.setVerifiedBy(admin);
        return toResponse(organizationRepository.save(org));
    }

    @Override
    @Transactional
    public void verifyHrMember(Long hrUserId, Long actorUserId) {
        if (hrUserId.equals(actorUserId)) {
            throw new ForbiddenException("No user can verify their own HR profile");
        }
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor user not found"));
        HrProfile hrProfile = hrProfileRepository.findByUserId(hrUserId)
                .orElseThrow(() -> new ResourceNotFoundException("HR profile not found"));

        if (actor.getRole() == Role.COMPANY_ADMIN) {
            HrProfile adminProfile = hrProfileRepository.findByUserId(actorUserId)
                    .orElseThrow(() -> new ForbiddenException("Company Admin profile not found"));
            if (!adminProfile.getOrganization().getId().equals(hrProfile.getOrganization().getId())) {
                throw new ForbiddenException("Company Admin can only verify HR members of their own organization");
            }
        }

        hrProfile.setVerifiedHr(true);
        hrProfileRepository.save(hrProfile);
    }

    private OrganizationResponse toResponse(Organization org) {
        return OrganizationResponse.builder()
                .id(org.getId())
                .name(org.getName())
                .domain(org.getDomain())
                .registrationNumber(org.getRegistrationNumber())
                .industry(org.getIndustry())
                .website(org.getWebsite())
                .companyPan(org.getCompanyPan())
                .gstNumber(org.getGstNumber())
                .registeredAddress(org.getRegisteredAddress())
                .status(org.getStatus())
                .createdAt(org.getCreatedAt())
                .build();
    }
}
