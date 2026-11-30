package com.offertrust.offer.service.impl;

import com.offertrust.candidate.domain.CandidateConsent;
import com.offertrust.candidate.domain.CandidateProfile;
import com.offertrust.candidate.repository.CandidateConsentRepository;
import com.offertrust.candidate.repository.CandidateProfileRepository;
import com.offertrust.core.exception.BadRequestException;
import com.offertrust.core.exception.ForbiddenException;
import com.offertrust.core.exception.ResourceNotFoundException;
import com.offertrust.fraud.domain.FraudReport;
import com.offertrust.fraud.enums.BlacklistTargetType;
import com.offertrust.fraud.enums.FraudReportStatus;
import com.offertrust.fraud.repository.FraudReportRepository;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.notification.enums.NotificationType;
import com.offertrust.notification.service.NotificationService;
import com.offertrust.offer.domain.Offer;
import com.offertrust.offer.domain.OfferAuditLog;
import com.offertrust.offer.dto.*;
import com.offertrust.offer.enums.OfferStatus;
import com.offertrust.offer.enums.VerificationStatus;
import com.offertrust.offer.repository.OfferAuditLogRepository;
import com.offertrust.offer.repository.OfferRepository;
import com.offertrust.offer.service.DocumentStorageService;
import com.offertrust.offer.service.OfferService;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.HrProfileRepository;
import com.offertrust.organization.repository.OrganizationRepository;
import com.offertrust.verification.service.VerificationOcrService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OfferServiceImpl implements OfferService {

    private final OfferRepository offerRepository;
    private final OfferAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final HrProfileRepository hrProfileRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final CandidateConsentRepository consentRepository;
    private final DocumentStorageService documentStorageService;
    private final VerificationOcrService ocrService;
    private final NotificationService notificationService;
    private final FraudReportRepository fraudReportRepository;

    @Override
    @Transactional
    public OfferResponse issueOfficialOffer(Long hrUserId, IssueOfferRequest request, MultipartFile document) {
        User hrUser = userRepository.findById(hrUserId)
                .orElseThrow(() -> new ResourceNotFoundException("HR user not found"));
        HrProfile hrProfile = hrProfileRepository.findByUserId(hrUserId)
                .orElseThrow(() -> new ForbiddenException("Only registered HR professionals can issue official offers"));
        if (!hrProfile.isCompanyAuthorized() || !hrProfile.isCanUploadOfferLetters()) {
            throw new ForbiddenException("HR is not authorized by Company Admin to issue/upload offer letters");
        }

        Organization org = hrProfile.getOrganization();
        if (org.getStatus() != OrganizationStatus.VERIFIED) {
            throw new ForbiddenException("Organization must be VERIFIED before issuing official offers");
        }

        User candidate = userRepository.findByEmailIgnoreCase(request.getCandidateEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with email: " + request.getCandidateEmail()));
        if (candidate.getRole() != Role.CANDIDATE) {
            throw new BadRequestException("Target user is not a candidate");
        }
        validateOfferDates(request.getJoiningDate(), request.getExpiryDate());

        DocumentStorageService.StoredDocument storedDoc = document != null && !document.isEmpty()
                ? documentStorageService.store(document)
                : null;
        VerificationOcrService.OfferOcrAnalysisResult ocr = ocrService.analyzeOfferLetter(
                document, org.getName(), request.getRoleTitle(), request.getCtcAmount());

        boolean duplicate = detectDuplicate(candidate.getId(), org.getId(), request.getRoleTitle(),
                storedDoc != null ? storedDoc.sha256Hash() : null);
        int riskScore = Math.min(100, ocr.fraudRiskScore() + (duplicate ? 40 : 0));
        boolean suspicious = ocr.suspiciousFlag() || duplicate;

        Offer offer = Offer.builder()
                .offerCode(generateOfferCode())
                .candidate(candidate)
                .organization(org)
                .issuedByHr(hrUser)
                .roleTitle(request.getRoleTitle().trim())
                .ctcAmount(request.getCtcAmount())
                .fixedComponent(request.getFixedComponent())
                .variableComponent(request.getVariableComponent())
                .currency(request.getCurrency() != null ? request.getCurrency() : "INR")
                .workLocation(request.getWorkLocation())
                .joiningDate(request.getJoiningDate())
                .expiryDate(request.getExpiryDate())
                .offerStatus(OfferStatus.OFFERED)
                .verificationStatus(duplicate ? VerificationStatus.PENDING_VERIFICATION : VerificationStatus.VERIFIED)
                .documentPath(storedDoc != null ? storedDoc.path() : null)
                .documentHash(storedDoc != null ? storedDoc.sha256Hash() : null)
                .candidateSubmitted(false)
                .duplicateFlagged(duplicate)
                .suspiciousFlagged(suspicious)
                .fraudRiskScore(riskScore)
                .fraudRiskRemarks(ocr.fraudRiskRemarks())
                .ocrExtractedText(ocr.extractedText())
                .verificationRemarks(duplicate ? "Flagged for duplicate offer or document hash review" : "Officially issued by verified organization HR")
                .verifiedBy(duplicate ? null : hrUser)
                .build();

        offer = offerRepository.save(offer);
        recordAudit(offer, hrUser, "OFFER_ISSUED",
                "Official offer issued by " + org.getName() + (duplicate ? " [DUPLICATE FLAGGED]" : ""));

        notificationService.send(
                candidate,
                duplicate ? NotificationType.DUPLICATE_DETECTED : NotificationType.OFFER_ISSUED,
                "New Official Offer from " + org.getName(),
                "Offer " + offer.getOfferCode() + " for role " + offer.getRoleTitle() + " has been issued."
        );

        if (duplicate) {
            notifyAndFlagDuplicate(offer, hrUser, BlacklistTargetType.HR, hrUser.getId(),
                    "HR (" + hrUser.getEmail() + ") issued a duplicate offer or reused an existing document hash.");
        }

        return toResponse(offer);
    }

    @Override
    @Transactional
    public OfferResponse uploadCandidateOffer(Long candidateId, UploadOfferRequest request, MultipartFile document) {
        User candidate = userRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));
        Organization org = organizationRepository.findById(request.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found"));
        validateOfferDates(request.getJoiningDate(), request.getExpiryDate());

        String externalCompany = request.getExternalCompanyName() != null
                && !request.getExternalCompanyName().isBlank()
                ? request.getExternalCompanyName().trim()
                : null;

        String effectiveRoleTitle;
        java.math.BigDecimal effectiveCtc;
        java.math.BigDecimal effectiveFixed;
        java.math.BigDecimal effectiveVariable;

        if (externalCompany == null) {
            if (request.getRoleTitle() == null || request.getRoleTitle().isBlank()) {
                throw new BadRequestException("Role title is required");
            }
            if (request.getCtcAmount() == null || request.getCtcAmount().compareTo(java.math.BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("CTC amount must be greater than 0");
            }
            if (request.getFixedComponent() == null || request.getVariableComponent() == null) {
                throw new BadRequestException("Fixed and variable components are required");
            }
            effectiveRoleTitle = request.getRoleTitle().trim();
            effectiveCtc = request.getCtcAmount();
            effectiveFixed = request.getFixedComponent();
            effectiveVariable = request.getVariableComponent();
        } else {
            effectiveRoleTitle = request.getRoleTitle() != null && !request.getRoleTitle().isBlank()
                    ? request.getRoleTitle().trim()
                    : "External Offer (" + externalCompany + ")";
            effectiveCtc = request.getCtcAmount() != null ? request.getCtcAmount() : java.math.BigDecimal.ZERO;
            effectiveFixed = request.getFixedComponent() != null ? request.getFixedComponent() : java.math.BigDecimal.ZERO;
            effectiveVariable = request.getVariableComponent() != null ? request.getVariableComponent() : java.math.BigDecimal.ZERO;
        }

        DocumentStorageService.StoredDocument storedDoc = documentStorageService.store(document);
        String ocrExpectedCompany = externalCompany != null ? externalCompany : org.getName();
        VerificationOcrService.OfferOcrAnalysisResult ocr = ocrService.analyzeOfferLetter(
                document, ocrExpectedCompany, effectiveRoleTitle, effectiveCtc);
        boolean duplicate = detectDuplicate(candidate.getId(), org.getId(), effectiveRoleTitle, storedDoc.sha256Hash());
        int riskScore = Math.min(100, ocr.fraudRiskScore() + (duplicate ? 40 : 0));
        boolean suspicious = ocr.suspiciousFlag() || duplicate;

        Offer offer = Offer.builder()
                .offerCode(generateOfferCode())
                .candidate(candidate)
                .organization(org)
                .externalCompanyName(externalCompany)
                .roleTitle(effectiveRoleTitle)
                .ctcAmount(effectiveCtc)
                .fixedComponent(effectiveFixed)
                .variableComponent(effectiveVariable)
                .currency(request.getCurrency() != null ? request.getCurrency() : "INR")
                .workLocation(request.getWorkLocation())
                .joiningDate(request.getJoiningDate())
                .expiryDate(request.getExpiryDate())
                .offerStatus(OfferStatus.OFFERED)
                .verificationStatus(VerificationStatus.PENDING_VERIFICATION)
                .documentPath(storedDoc.path())
                .documentHash(storedDoc.sha256Hash())
                .candidateSubmitted(true)
                .duplicateFlagged(duplicate)
                .suspiciousFlagged(suspicious)
                .fraudRiskScore(riskScore)
                .fraudRiskRemarks(ocr.fraudRiskRemarks())
                .ocrExtractedText(ocr.extractedText())
                .verificationRemarks(duplicate
                        ? "Duplicate offer or document hash detected during upload"
                        : externalCompany != null
                                ? "External offer from " + externalCompany + " submitted for manual HR contact & verification"
                                : "Awaiting HR/Admin verification")
                .build();

        offer = offerRepository.save(offer);
        recordAudit(offer, candidate, "CANDIDATE_UPLOADED",
                (externalCompany != null
                        ? "Candidate uploaded external offer from " + externalCompany + " for verification"
                        : "Candidate uploaded offer letter for verification")
                        + (duplicate ? " [DUPLICATE FLAGGED]" : ""));

        String notifyTitle = externalCompany != null
                ? "External Offer Submitted for Verification"
                : "Candidate Offer Uploaded for Review";
        String notifyMsg = candidate.getFullName() + " (" + candidate.getEmail() + ") shared "
                + (externalCompany != null ? "an external offer from " + externalCompany : "an offer")
                + " (" + offer.getOfferCode() + "). Review extracted PDF details to validate and verify.";
        hrProfileRepository.findByOrganizationId(org.getId()).stream()
                .filter(HrProfile::isCompanyAuthorized)
                .forEach(hr -> notificationService.send(
                        hr.getUser(),
                        NotificationType.OFFER_ISSUED,
                        notifyTitle,
                        notifyMsg
                ));

        if (duplicate) {
            notificationService.send(
                    candidate,
                    NotificationType.DUPLICATE_DETECTED,
                    "Duplicate Offer Flagged",
                    "Your uploaded offer " + offer.getOfferCode() + " matched an existing offer or document hash."
            );
            notifyAndFlagDuplicate(offer, candidate, BlacklistTargetType.CANDIDATE, candidate.getId(),
                    "Candidate (" + candidate.getEmail() + ") uploaded a duplicate offer or reused an existing document hash.");
        }

        return toResponse(offer);
    }

    @Override
    @Transactional
    public OfferResponse verifyOffer(Long offerId, Long verifierUserId, VerifyOfferRequest request) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        User verifier = userRepository.findById(verifierUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Verifier not found"));

        if (verifier.getRole() == Role.HR || verifier.getRole() == Role.COMPANY_ADMIN) {
            HrProfile hrProfile = hrProfileRepository.findByUserId(verifierUserId)
                    .orElseThrow(() -> new ForbiddenException("HR profile not found"));
            if (!hrProfile.getOrganization().getId().equals(offer.getOrganization().getId())) {
                throw new ForbiddenException("HR can only verify offers belonging to their own organization");
            }
        }

        offer.setVerificationStatus(request.getVerificationStatus());
        offer.setVerificationRemarks(request.getRemarks());
        offer.setVerifiedBy(verifier);
        offer = offerRepository.save(offer);

        recordAudit(offer, verifier, "VERIFICATION_UPDATED",
                "Status set to " + request.getVerificationStatus() +
                        (request.getRemarks() != null ? " | Remarks: " + request.getRemarks() : ""));

        NotificationType notifType = request.getVerificationStatus() == VerificationStatus.VERIFIED
                ? NotificationType.OFFER_VERIFIED
                : NotificationType.OFFER_REJECTED;
        notificationService.send(
                offer.getCandidate(),
                notifType,
                "Offer Verification Update: " + offer.getOfferCode(),
                "Your offer for " + offer.getRoleTitle() + " at " + offer.getOrganization().getName()
                        + " is now " + request.getVerificationStatus()
        );

        return toResponse(offer);
    }

    @Override
    @Transactional
    public OfferResponse updateOfferStatus(Long offerId, Long actorUserId, UpdateOfferStatusRequest request) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Long offerOrgId = offer.getOrganization().getId();
        boolean isCandidateOwner = offer.getCandidate().getId().equals(actorUserId);
        boolean isHrOwner = actor.getRole() == Role.HR
                && offer.getIssuedByHr() != null
                && offer.getIssuedByHr().getId().equals(actorUserId);
        boolean isCompanyAdmin = actor.getRole() == Role.COMPANY_ADMIN
                && hrProfileRepository.findByUserId(actorUserId)
                        .map(hr -> hr.getOrganization().getId().equals(offerOrgId))
                        .orElse(false);

        if (!isCandidateOwner && !isHrOwner && !isCompanyAdmin && actor.getRole() != Role.PLATFORM_ADMIN) {
            throw new ForbiddenException("You are not authorized to update this offer's status");
        }
        if (actor.getRole() == Role.CANDIDATE
                && request.getOfferStatus() != OfferStatus.ACCEPTED
                && request.getOfferStatus() != OfferStatus.DECLINED) {
            throw new ForbiddenException("Candidates can only accept or decline an offer");
        }

        offer.setOfferStatus(request.getOfferStatus());
        offer = offerRepository.save(offer);

        recordAudit(offer, actor, "OFFER_STATUS_UPDATED",
                "Offer status changed to " + request.getOfferStatus() +
                        (request.getRemarks() != null ? " | " + request.getRemarks() : ""));

        notificationService.send(
                offer.getCandidate(),
                NotificationType.OFFER_STATUS_UPDATED,
                "Offer Status Updated: " + offer.getOfferCode(),
                "Offer status changed to " + request.getOfferStatus()
        );

        return toResponse(offer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> getCandidateOffers(Long candidateId) {
        return offerRepository.findByCandidateIdOrderByCreatedAtDesc(candidateId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> getOrganizationOffers(Long hrUserId) {
        User actor = userRepository.findById(hrUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        HrProfile hrProfile = hrProfileRepository.findByUserId(hrUserId)
                .orElseThrow(() -> new ForbiddenException("HR profile not found"));
        if (!hrProfile.isCompanyAuthorized()) {
            throw new ForbiddenException("HR is not yet authorized by Company Admin");
        }
        List<Offer> offers;
        if (actor.getRole() == Role.HR) {
            java.util.Map<Long, Offer> scoped = new java.util.LinkedHashMap<>();
            offerRepository.findByIssuedByHrIdOrderByCreatedAtDesc(hrUserId)
                    .forEach(o -> scoped.put(o.getId(), o));
            offerRepository.findByOrganizationIdAndCandidateSubmittedTrueOrderByCreatedAtDesc(hrProfile.getOrganization().getId())
                    .forEach(o -> scoped.putIfAbsent(o.getId(), o));
            offers = new java.util.ArrayList<>(scoped.values());
        } else {
            offers = offerRepository.findByOrganizationIdOrderByCreatedAtDesc(hrProfile.getOrganization().getId());
        }
        return offers.stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OfferResponse verifyByOfferCode(String offerCode) {
        Offer offer = offerRepository.findByOfferCodeIgnoreCase(offerCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found for code: " + offerCode));
        return toResponse(offer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OfferAuditLogResponse> getOfferAuditTrail(Long offerId, Long actorUserId) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean allowed = switch (actor.getRole()) {
            case PLATFORM_ADMIN, PLACEMENT_COORDINATOR -> true;
            case CANDIDATE -> offer.getCandidate().getId().equals(actorUserId);
            case HR -> (offer.getIssuedByHr() != null && offer.getIssuedByHr().getId().equals(actorUserId))
                    || (offer.isCandidateSubmitted()
                            && hrProfileRepository.findByUserId(actorUserId)
                                    .map(hr -> hr.getOrganization().getId().equals(offer.getOrganization().getId()))
                                    .orElse(false));
            case COMPANY_ADMIN -> hrProfileRepository.findByUserId(actorUserId)
                    .map(hr -> hr.getOrganization().getId().equals(offer.getOrganization().getId()))
                    .orElse(false);
        };
        if (!allowed) {
            throw new ForbiddenException("You do not have permission to view this offer's audit trail");
        }

        return auditLogRepository.findByOfferIdOrderByCreatedAtDesc(offerId)
                .stream()
                .map(log -> OfferAuditLogResponse.builder()
                        .id(log.getId())
                        .actorName(log.getActor().getFullName())
                        .actorRole(log.getActor().getRole().name())
                        .action(log.getAction())
                        .details(log.getDetails())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CandidateOfferCheckResponse checkCandidateOffersForHr(Long hrUserId, String candidateEmail) {
        HrProfile hrProfile = hrProfileRepository.findByUserId(hrUserId)
                .orElseThrow(() -> new ForbiddenException("HR profile not found"));
        if (!hrProfile.isCompanyAuthorized() || !hrProfile.isCanSearchCandidates()) {
            throw new ForbiddenException("HR is not authorized by Company Admin to search candidate offers");
        }
        Organization requestingOrg = hrProfile.getOrganization();
        if (requestingOrg.getStatus() != OrganizationStatus.VERIFIED) {
            throw new ForbiddenException("Only verified organizations can check candidate offer status");
        }

        User candidate = userRepository.findByEmailIgnoreCase(candidateEmail.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found"));

        CandidateProfile profile = candidateProfileRepository.findByUserId(candidate.getId()).orElse(null);
        Optional<CandidateConsent> consentOpt = consentRepository
                .findByCandidateIdAndOrganizationId(candidate.getId(), requestingOrg.getId())
                .filter(c -> c.getExpiresAt() == null || c.getExpiresAt().isAfter(Instant.now()));

        boolean allowCount = consentOpt.map(CandidateConsent::isCanViewOfferCount)
                .orElse(profile == null || profile.isAllowHrOfferCountCheck());

        if (!allowCount) {
            throw new ForbiddenException("Candidate has not granted consent to check offer status");
        }

        boolean allowComp = consentOpt.map(CandidateConsent::isCanViewCompensation)
                .orElse(profile != null && profile.isAllowCompensationSharingDefault());

        List<Offer> verifiedOffers = offerRepository.findByCandidateIdOrderByCreatedAtDesc(candidate.getId())
                .stream()
                .filter(o -> o.getVerificationStatus() == VerificationStatus.VERIFIED)
                .toList();

        List<CandidateOfferCheckResponse.AuthorizedCompensationSummary> authorizedList = allowComp
                ? verifiedOffers.stream().map(o -> CandidateOfferCheckResponse.AuthorizedCompensationSummary.builder()
                        .offerCode(o.getOfferCode())
                        .organizationName(o.getOrganization().getName())
                        .roleTitle(o.getRoleTitle())
                        .ctcAmount(o.getCtcAmount())
                        .fixedComponent(o.getFixedComponent())
                        .variableComponent(o.getVariableComponent())
                        .currency(o.getCurrency())
                        .offerStatus(o.getOfferStatus().name())
                        .build()).toList()
                : List.of();

        return CandidateOfferCheckResponse.builder()
                .candidateEmail(candidate.getEmail())
                .holdsVerifiedOffer(!verifiedOffers.isEmpty())
                .verifiedOfferCount(verifiedOffers.size())
                .compensationShared(allowComp)
                .authorizedOffers(authorizedList)
                .build();
    }

    private boolean detectDuplicate(Long candidateId, Long orgId, String roleTitle, String documentHash) {
        boolean sameRoleExists = offerRepository
                .existsByCandidateIdAndOrganizationIdAndRoleTitleIgnoreCaseAndVerificationStatusNot(
                        candidateId, orgId, roleTitle.trim(), VerificationStatus.REJECTED);
        boolean sameDocHashExists = documentHash != null && !offerRepository.findByDocumentHash(documentHash).isEmpty();
        return sameRoleExists || sameDocHashExists;
    }

    private void notifyAndFlagDuplicate(
            Offer offer,
            User actor,
            BlacklistTargetType targetType,
            Long targetEntityId,
            String details
    ) {
        fraudReportRepository.save(FraudReport.builder()
                .reportedBy(actor)
                .offer(offer)
                .targetType(targetType)
                .targetEntityId(targetEntityId)
                .reason("Auto-flagged duplicate offer / document hash (" + offer.getOfferCode() + ")")
                .evidenceDetails(details + " Risk Score: " + offer.getFraudRiskScore() + "/100.")
                .status(FraudReportStatus.OPEN)
                .build());

        String title = "Duplicate Offer Detected (" + offer.getOfferCode() + ")";
        String message = details + " Review under Fraud Reports.";

        for (User coordinator : userRepository.findByRole(Role.PLACEMENT_COORDINATOR)) {
            notificationService.send(coordinator, NotificationType.DUPLICATE_DETECTED, title, message);
        }
        for (User admin : userRepository.findByRole(Role.PLATFORM_ADMIN)) {
            notificationService.send(admin, NotificationType.DUPLICATE_DETECTED, title, message);
        }
    }

    private void recordAudit(Offer offer, User actor, String action, String details) {
        auditLogRepository.save(OfferAuditLog.builder()
                .offer(offer)
                .actor(actor)
                .action(action)
                .details(details)
                .build());
    }

    private String generateOfferCode() {
        return "OT-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static void validateOfferDates(java.time.LocalDate joiningDate, java.time.LocalDate expiryDate) {
        java.time.LocalDate today = java.time.LocalDate.now();
        if (joiningDate != null && joiningDate.isBefore(today)) {
            throw new BadRequestException("Joining date cannot be in the past");
        }
        if (expiryDate != null && expiryDate.isBefore(today)) {
            throw new BadRequestException("Offer expiry date cannot be in the past");
        }
        if (joiningDate != null && expiryDate != null && expiryDate.isBefore(joiningDate)) {
            throw new BadRequestException("Offer expiry date cannot be earlier than the joining date");
        }
    }

    private OfferResponse toResponse(Offer o) {
        return OfferResponse.builder()
                .id(o.getId())
                .offerCode(o.getOfferCode())
                .candidateId(o.getCandidate().getId())
                .candidateName(o.getCandidate().getFullName())
                .candidateEmail(o.getCandidate().getEmail())
                .organizationId(o.getOrganization().getId())
                .organizationName(o.getOrganization().getName())
                .roleTitle(o.getRoleTitle())
                .ctcAmount(o.getCtcAmount())
                .fixedComponent(o.getFixedComponent())
                .variableComponent(o.getVariableComponent())
                .currency(o.getCurrency())
                .workLocation(o.getWorkLocation())
                .joiningDate(o.getJoiningDate())
                .expiryDate(o.getExpiryDate())
                .offerStatus(o.getOfferStatus())
                .verificationStatus(o.getVerificationStatus())
                .candidateSubmitted(o.isCandidateSubmitted())
                .externalCompanyName(o.getExternalCompanyName())
                .ocrExtractedText(o.getOcrExtractedText())
                .duplicateFlagged(o.isDuplicateFlagged())
                .suspiciousFlagged(o.isSuspiciousFlagged())
                .fraudRiskScore(o.getFraudRiskScore())
                .fraudRiskRemarks(o.getFraudRiskRemarks())
                .documentHash(o.getDocumentHash())
                .verificationRemarks(o.getVerificationRemarks())
                .createdAt(o.getCreatedAt())
                .updatedAt(o.getUpdatedAt())
                .build();
    }
}
