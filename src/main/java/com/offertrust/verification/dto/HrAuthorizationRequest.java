package com.offertrust.verification.dto;

import lombok.Data;

@Data
public class HrAuthorizationRequest {
    private boolean companyAuthorized;
    private boolean canSearchCandidates;
    private boolean canUploadOfferLetters;
    private String remarks;
    private String rejectionReason;
}
