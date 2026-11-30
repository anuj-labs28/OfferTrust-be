package com.offertrust.iam.dto;

import com.offertrust.iam.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private Long userId;
    private String publicUuid;
    private String fullName;
    private String email;
    private Role role;
    private boolean active;
    private boolean blacklisted;

    // HR / Company Admin fields
    private String designation;
    private String workEmail;
    private String applicationStatus;
    private Boolean companyAuthorized;
    private Boolean canSearchCandidates;
    private Boolean canUploadOfferLetters;
    private Long organizationId;
    private String organizationName;
    private String organizationDomain;
    private String organizationRegistrationNumber;
    private String organizationStatus;
    private String industry;
    private String website;
    private String companyPan;
    private String gstNumber;
    private String registeredAddress;

    // Placement Coordinator fields
    private String contactNumber;
    private String personalEmail;
    private String collegeName;
    private String officialCollegeEmail;
    private String employeeId;
    private String coordinatorApplicationStatus;
}
