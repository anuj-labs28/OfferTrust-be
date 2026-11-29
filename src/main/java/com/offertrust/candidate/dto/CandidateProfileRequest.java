package com.offertrust.candidate.dto;

import com.offertrust.verification.enums.CandidateType;
import lombok.Data;

@Data
public class CandidateProfileRequest {
    private String phone;
    private String university;
    private String degree;
    private Integer graduationYear;
    private String nationalId;
    private CandidateType candidateType;
    private Boolean allowHrOfferCountCheck;
    private Boolean allowCompensationSharingDefault;
}
