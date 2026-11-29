package com.offertrust.organization.dto;

import com.offertrust.organization.enums.OrganizationStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class OrganizationResponse {
    private Long id;
    private String name;
    private String domain;
    private String registrationNumber;
    private String industry;
    private String website;
    private String companyPan;
    private String gstNumber;
    private String registeredAddress;
    private OrganizationStatus status;
    private Instant createdAt;
}
