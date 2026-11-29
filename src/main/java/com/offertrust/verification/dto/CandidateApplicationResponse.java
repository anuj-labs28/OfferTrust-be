package com.offertrust.verification.dto;

import com.offertrust.verification.enums.ApplicationStatus;
import com.offertrust.verification.enums.CandidateType;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CandidateApplicationResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String university;
    private String degree;
    private Integer graduationYear;
    private CandidateType candidateType;
    private ApplicationStatus applicationStatus;
    private String verificationRemarks;
    private String rejectionReason;
    private List<VerificationDocumentResponse> documents;
}
