package com.offertrust.organization.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OrganizationRequest {
    @NotBlank(message = "Organization name is required")
    private String name;

    @NotBlank(message = "Domain is required")
    private String domain;

    @NotBlank(message = "Registration number is required")
    private String registrationNumber;

    private String industry;
    private String website;
    private String companyPan;
    private String gstNumber;
    private String registeredAddress;
}
