package com.offertrust.candidate.dto;

import com.offertrust.verification.enums.ApplicationStatus;
import com.offertrust.verification.enums.CandidateType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CandidateProfileResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String university;
    private String degree;
    private Integer graduationYear;
    private CandidateType candidateType;
    private ApplicationStatus applicationStatus;
    private boolean allowHrOfferCountCheck;
    private boolean allowCompensationSharingDefault;
    private boolean blacklisted;
}
