package com.offertrust.candidate.service;

import com.offertrust.candidate.dto.CandidateProfileRequest;
import com.offertrust.candidate.dto.CandidateProfileResponse;
import com.offertrust.candidate.dto.ConsentRequest;
import com.offertrust.candidate.dto.ConsentResponse;

import java.util.List;

public interface CandidateService {
    CandidateProfileResponse getProfile(Long userId);
    CandidateProfileResponse updateProfile(Long userId, CandidateProfileRequest request);
    ConsentResponse upsertConsent(Long candidateId, ConsentRequest request);
    List<ConsentResponse> getConsents(Long candidateId);
}
