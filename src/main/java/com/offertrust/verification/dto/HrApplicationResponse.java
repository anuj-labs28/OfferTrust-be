package com.offertrust.verification.dto;

import com.offertrust.verification.enums.ApplicationStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class HrApplicationResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String role;
    private Long organizationId;
    private String organizationName;
    private String organizationStatus;
    private String designation;
    private ApplicationStatus applicationStatus;
    private boolean verifiedHr;
    private boolean companyAuthorized;
    private boolean canSearchCandidates;
    private boolean canUploadOfferLetters;
    private String authorizationRemarks;
    private String rejectionReason;
    private List<VerificationDocumentResponse> documents;
}
