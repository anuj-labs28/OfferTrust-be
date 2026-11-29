package com.offertrust.candidate.service.impl;

import com.offertrust.candidate.domain.CandidateConsent;
import com.offertrust.candidate.domain.CandidateProfile;
import com.offertrust.candidate.dto.CandidateProfileRequest;
import com.offertrust.candidate.dto.CandidateProfileResponse;
import com.offertrust.candidate.dto.ConsentRequest;
import com.offertrust.candidate.dto.ConsentResponse;
import com.offertrust.candidate.repository.CandidateConsentRepository;
import com.offertrust.candidate.repository.CandidateProfileRepository;
import com.offertrust.candidate.service.CandidateService;
import com.offertrust.core.exception.ResourceNotFoundException;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.offer.service.DocumentStorageService;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CandidateServiceImpl implements CandidateService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final CandidateConsentRepository consentRepository;
    private final OrganizationRepository organizationRepository;
    private final DocumentStorageService documentStorageService;

    @Override
    @Transactional(readOnly = true)
    public CandidateProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));
        CandidateProfile profile = candidateProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));

        return toProfileResponse(user, profile);
    }

    @Override
    @Transactional
    public CandidateProfileResponse updateProfile(Long userId, CandidateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));
        CandidateProfile profile = candidateProfileRepository.findByUserId(userId)
                .orElseGet(() -> CandidateProfile.builder().user(user).build());

        if (request.getPhone() != null) profile.setPhone(request.getPhone());
        if (request.getUniversity() != null) profile.setUniversity(request.getUniversity());
        if (request.getDegree() != null) profile.setDegree(request.getDegree());
        if (request.getGraduationYear() != null) profile.setGraduationYear(request.getGraduationYear());
        if (request.getNationalId() != null && !request.getNationalId().isBlank()) {
            profile.setNationalIdHash(documentStorageService.computeSha256(
                    request.getNationalId().trim().getBytes(StandardCharsets.UTF_8)));
        }
        if (request.getCandidateType() != null) {
            profile.setCandidateType(request.getCandidateType());
        }
        if (request.getAllowHrOfferCountCheck() != null) {
            profile.setAllowHrOfferCountCheck(request.getAllowHrOfferCountCheck());
        }
        if (request.getAllowCompensationSharingDefault() != null) {
            profile.setAllowCompensationSharingDefault(request.getAllowCompensationSharingDefault());
        }

        profile = candidateProfileRepository.save(profile);
        return toProfileResponse(user, profile);
    }

    @Override
    @Transactional
    public ConsentResponse upsertConsent(Long candidateId, ConsentRequest request) {
        User candidate = userRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));
        Organization organization = organizationRepository.findById(request.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));

        CandidateConsent consent = consentRepository
                .findByCandidateIdAndOrganizationId(candidateId, organization.getId())
                .orElseGet(() -> CandidateConsent.builder()
                        .candidate(candidate)
                        .organization(organization)
                        .build());

        consent.setCanViewOfferCount(request.isCanViewOfferCount());
        consent.setCanViewCompensation(request.isCanViewCompensation());
        consent.setExpiresAt(request.getExpiresAt());

        consent = consentRepository.save(consent);
        return toConsentResponse(consent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConsentResponse> getConsents(Long candidateId) {
        return consentRepository.findByCandidateId(candidateId)
                .stream()
                .map(this::toConsentResponse)
                .toList();
    }

    private CandidateProfileResponse toProfileResponse(User user, CandidateProfile p) {
        return CandidateProfileResponse.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(p.getPhone())
                .university(p.getUniversity())
                .degree(p.getDegree())
                .graduationYear(p.getGraduationYear())
                .candidateType(p.getCandidateType())
                .applicationStatus(p.getApplicationStatus())
                .allowHrOfferCountCheck(p.isAllowHrOfferCountCheck())
                .allowCompensationSharingDefault(p.isAllowCompensationSharingDefault())
                .blacklisted(user.isBlacklisted())
                .build();
    }

    private ConsentResponse toConsentResponse(CandidateConsent c) {
        return ConsentResponse.builder()
                .id(c.getId())
                .candidateId(c.getCandidate().getId())
                .organizationId(c.getOrganization().getId())
                .organizationName(c.getOrganization().getName())
                .canViewOfferCount(c.isCanViewOfferCount())
                .canViewCompensation(c.isCanViewCompensation())
                .expiresAt(c.getExpiresAt())
                .build();
    }
}
