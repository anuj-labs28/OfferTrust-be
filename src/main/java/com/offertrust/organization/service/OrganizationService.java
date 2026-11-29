package com.offertrust.organization.service;

import com.offertrust.organization.dto.OrganizationRequest;
import com.offertrust.organization.dto.OrganizationResponse;
import com.offertrust.organization.dto.VerifyOrganizationRequest;

import java.util.List;

public interface OrganizationService {
    OrganizationResponse registerOrganization(OrganizationRequest request);
    List<OrganizationResponse> getVerifiedOrganizations();
    List<OrganizationResponse> getAllOrganizations();
    OrganizationResponse verifyOrganization(Long orgId, VerifyOrganizationRequest request, Long adminUserId);
    void verifyHrMember(Long hrUserId, Long actorUserId);
}
