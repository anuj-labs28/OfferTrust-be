package com.offertrust.verification.dto;

import com.offertrust.verification.enums.ApplicationStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CoordinatorApplicationResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String contactNumber;
    private String personalEmail;
    private String collegeName;
    private String officialCollegeEmail;
    private String employeeId;
    private ApplicationStatus applicationStatus;
    private String verificationRemarks;
    private String rejectionReason;
    private List<VerificationDocumentResponse> documents;
}
