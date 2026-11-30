package com.offertrust.verification.service.impl;

import com.offertrust.candidate.domain.CandidateProfile;
import com.offertrust.candidate.repository.CandidateProfileRepository;
import com.offertrust.core.exception.BadRequestException;
import com.offertrust.core.exception.ForbiddenException;
import com.offertrust.core.exception.ResourceNotFoundException;
import com.offertrust.iam.domain.User;
import com.offertrust.iam.enums.Role;
import com.offertrust.iam.repository.UserRepository;
import com.offertrust.notification.enums.NotificationType;
import com.offertrust.notification.service.NotificationService;
import com.offertrust.offer.service.DocumentStorageService;
import com.offertrust.organization.domain.HrProfile;
import com.offertrust.organization.domain.Organization;
import com.offertrust.organization.enums.OrganizationStatus;
import com.offertrust.organization.repository.HrProfileRepository;
import com.offertrust.organization.repository.OrganizationRepository;
import com.offertrust.verification.domain.PlacementCoordinatorProfile;
import com.offertrust.verification.domain.VerificationAuditLog;
import com.offertrust.verification.domain.VerificationDocument;
import com.offertrust.verification.dto.*;
import com.offertrust.verification.enums.*;
import com.offertrust.verification.repository.PlacementCoordinatorProfileRepository;
import com.offertrust.verification.repository.VerificationAuditLogRepository;
import com.offertrust.verification.repository.VerificationDocumentRepository;
import com.offertrust.verification.service.VerificationOcrService;
import com.offertrust.verification.service.VerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class VerificationServiceImpl implements VerificationService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final HrProfileRepository hrProfileRepository;
    private final OrganizationRepository organizationRepository;
    private final PlacementCoordinatorProfileRepository coordinatorProfileRepository;
    private final VerificationDocumentRepository documentRepository;
    private final VerificationAuditLogRepository auditLogRepository;
    private final DocumentStorageService documentStorageService;
    private final VerificationOcrService ocrService;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public List<DocumentChecklistItemResponse> getMyChecklist(Long userId) {
        User user = getUser(userId);
        List<DocumentType> expectedTypes = resolveExpectedDocumentTypes(user);
        Map<DocumentType, VerificationDocument> latestByType = new EnumMap<>(DocumentType.class);
        documentRepository.findByOwnerUserIdAndCurrentVersionTrueOrderByDocumentTypeAsc(userId)
                .forEach(doc -> latestByType.put(doc.getDocumentType(), doc));

        return expectedTypes.stream().map(type -> {
            VerificationDocument doc = latestByType.get(type);
            return DocumentChecklistItemResponse.builder()
                    .documentType(type)
                    .displayName(type.getDisplayName())
                    .required(type.isRequired())
                    .currentStatus(doc != null ? doc.getStatus() : DocumentStatus.NOT_UPLOADED)
                    .currentDocumentId(doc != null ? doc.getId() : null)
                    .currentVersion(doc != null ? doc.getVersionNumber() : 0)
                    .remarks(doc != null ? doc.getRemarks() : null)
                    .rejectionReason(doc != null ? doc.getRejectionReason() : null)
                    .build();
        }).toList();
    }

    @Override
    @Transactional
    public VerificationDocumentResponse uploadDocument(
            Long userId, DocumentType documentType, MultipartFile file, LocalDate expiresAt) {
        User owner = getUser(userId);
        List<DocumentType> allowedTypes = resolveExpectedDocumentTypes(owner);
        if (!allowedTypes.contains(documentType)) {
            throw new BadRequestException("Document type " + documentType + " is not applicable for role " + owner.getRole());
        }

        DocumentStorageService.StoredDocument stored = documentStorageService.store(file);
        VerificationOcrService.OcrExtractionResult ocr = ocrService.extractAndCompare(file, owner);

        boolean duplicateAcrossUsers = !documentRepository
                .findBySha256HashAndOwnerUserIdNot(stored.sha256Hash(), userId)
                .isEmpty();

        Optional<VerificationDocument> previousOpt = documentRepository
                .findTopByOwnerUserIdAndDocumentTypeOrderByVersionNumberDesc(userId, documentType);
        int nextVersion = previousOpt.map(prev -> {
            prev.setCurrentVersion(false);
            documentRepository.save(prev);
            return prev.getVersionNumber() + 1;
        }).orElse(1);

        StringBuilder flagReasons = new StringBuilder();
        if (duplicateAcrossUsers) {
            flagReasons.append("Duplicate file hash detected across another user account. ");
        }
        if (ocr.flagReason() != null) {
            flagReasons.append(ocr.flagReason());
        }

        VerificationDocument doc = VerificationDocument.builder()
                .ownerUser(owner)
                .targetRole(owner.getRole())
                .documentType(documentType)
                .versionNumber(nextVersion)
                .currentVersion(true)
                .fileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document")
                .filePath(stored.path())
                .contentType(file.getContentType())
                .fileSizeBytes(file.getSize())
                .sha256Hash(stored.sha256Hash())
                .ocrExtractedText(ocr.extractedText())
                .ocrExtractedFieldsJson(ocr.extractedFieldsJson())
                .ocrMismatchFlag(ocr.mismatchFlag())
                .duplicateFlag(duplicateAcrossUsers)
                .suspiciousFlag(ocr.suspiciousFlag() || duplicateAcrossUsers)
                .flagReason(flagReasons.isEmpty() ? null : flagReasons.toString().trim())
                .status(DocumentStatus.PENDING_REVIEW)
                .expiresAt(expiresAt)
                .build();

        doc = documentRepository.save(doc);

        recordAudit(owner, doc.getId(), owner, VerificationAction.DOCUMENT_UPLOADED,
                previousOpt.map(p -> p.getStatus().name()).orElse(DocumentStatus.NOT_UPLOADED.name()),
                doc.getStatus().name(),
                "Uploaded version " + nextVersion + " of " + documentType.name(),
                null);

        return toDocumentResponse(doc);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VerificationDocumentResponse> getMyDocuments(Long userId) {
        return documentRepository.findByOwnerUserIdAndCurrentVersionTrueOrderByDocumentTypeAsc(userId)
                .stream().map(this::toDocumentResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VerificationDocumentResponse> getDocumentVersions(Long requesterId, Long targetUserId, DocumentType documentType) {
        assertCanViewTarget(getUser(requesterId), getUser(targetUserId));
        return documentRepository.findByOwnerUserIdAndDocumentTypeOrderByVersionNumberDesc(targetUserId, documentType)
                .stream().map(this::toDocumentResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VerificationAuditLogResponse> getAuditHistory(Long requesterId, Long targetUserId) {
        assertCanViewTarget(getUser(requesterId), getUser(targetUserId));
        return auditLogRepository.findByTargetUserIdOrderByCreatedAtDesc(targetUserId)
                .stream().map(this::toAuditResponse).toList();
    }

    // ==================== 1. SUPER ADMIN -> PLACEMENT COORDINATOR ====================

    @Override
    @Transactional(readOnly = true)
    public List<CoordinatorApplicationResponse> getCoordinatorApplications() {
        return userRepository.findByRole(Role.PLACEMENT_COORDINATOR).stream()
                .map(this::toCoordinatorResponse)
                .toList();
    }

    @Override
    @Transactional
    public VerificationDocumentResponse reviewCoordinatorDocument(Long adminId, Long documentId, DocumentReviewRequest request) {
        User admin = requireRole(adminId, Role.PLATFORM_ADMIN);
        VerificationDocument doc = getDocument(documentId);
        if (doc.getTargetRole() != Role.PLACEMENT_COORDINATOR) {
            throw new ForbiddenException("Super Admin document review endpoint is for Placement Coordinator documents");
        }
        return applyDocumentReview(admin, doc, request);
    }

    @Override
    @Transactional
    public CoordinatorApplicationResponse reviewCoordinatorApplication(
            Long adminId, Long coordinatorUserId, ApplicationReviewRequest request) {
        User admin = requireRole(adminId, Role.PLATFORM_ADMIN);
        preventSelfApproval(adminId, coordinatorUserId);

        User coordinator = getUser(coordinatorUserId);
        if (coordinator.getRole() != Role.PLACEMENT_COORDINATOR) {
            throw new BadRequestException("Target user is not a Placement Coordinator");
        }

        PlacementCoordinatorProfile profile = coordinatorProfileRepository.findByUserId(coordinatorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement Coordinator profile not found"));

        String prev = profile.getApplicationStatus().name();
        profile.setApplicationStatus(request.getStatus());
        profile.setVerificationRemarks(request.getRemarks());
        profile.setRejectionReason(request.getRejectionReason());
        profile.setReviewedBy(admin);
        coordinatorProfileRepository.save(profile);

        recordApplicationAudit(coordinator, admin, prev, request.getStatus(), request.getRemarks(), request.getRejectionReason());
        notifyApplicationDecision(coordinator, "Placement Coordinator", request);
        return toCoordinatorResponse(coordinator);
    }

    // ==================== 2. PLACEMENT COORDINATOR -> COMPANY ADMIN & HR ====================

    @Override
    @Transactional(readOnly = true)
    public List<HrApplicationResponse> getCompanyAdminAndHrApplications(Long coordinatorId) {
        requireApprovedCoordinator(coordinatorId);
        List<HrApplicationResponse> list = new ArrayList<>();
        userRepository.findByRole(Role.COMPANY_ADMIN).forEach(u -> list.add(toHrApplicationResponse(u)));
        userRepository.findByRole(Role.HR).forEach(u -> list.add(toHrApplicationResponse(u)));
        return list;
    }

    @Override
    @Transactional
    public VerificationDocumentResponse reviewCompanyOrHrDocument(Long coordinatorId, Long documentId, DocumentReviewRequest request) {
        User coordinator = requireApprovedCoordinator(coordinatorId);
        VerificationDocument doc = getDocument(documentId);
        if (doc.getTargetRole() != Role.COMPANY_ADMIN && doc.getTargetRole() != Role.HR) {
            throw new ForbiddenException("Placement Coordinator can only review Company Admin and HR documents");
        }
        return applyDocumentReview(coordinator, doc, request);
    }

    @Override
    @Transactional
    public HrApplicationResponse reviewCompanyOrHrApplication(
            Long coordinatorId, Long targetUserId, ApplicationReviewRequest request) {
        User coordinator = requireApprovedCoordinator(coordinatorId);
        preventSelfApproval(coordinatorId, targetUserId);

        User target = getUser(targetUserId);
        if (target.getRole() != Role.COMPANY_ADMIN && target.getRole() != Role.HR) {
            throw new BadRequestException("Target user must be COMPANY_ADMIN or HR");
        }

        HrProfile hrProfile = hrProfileRepository.findByUserId(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("HR / Company Admin profile not found"));

        if (target.getRole() == Role.HR
                && request.getStatus() == ApplicationStatus.APPROVED
                && !hrProfile.isCompanyAuthorized()) {
            throw new ForbiddenException(
                    "Company Admin must authorize this HR member first before Placement Coordinator can approve them");
        }

        String prev = hrProfile.getApplicationStatus().name();
        hrProfile.setApplicationStatus(request.getStatus());
        hrProfile.setVerifiedHr(request.getStatus() == ApplicationStatus.APPROVED);
        hrProfile.setAuthorizationRemarks(request.getRemarks());
        hrProfile.setRejectionReason(request.getRejectionReason());

        if (target.getRole() == Role.COMPANY_ADMIN) {
            Organization org = hrProfile.getOrganization();
            if (request.getStatus() == ApplicationStatus.APPROVED) {
                org.setStatus(OrganizationStatus.VERIFIED);
                org.setVerifiedBy(coordinator);
                hrProfile.setCompanyAuthorized(true);
                hrProfile.setCanSearchCandidates(true);
                hrProfile.setCanUploadOfferLetters(true);
            } else if (request.getStatus() == ApplicationStatus.SUSPENDED) {
                org.setStatus(OrganizationStatus.SUSPENDED);
            }
            org.setVerificationRemarks(request.getRemarks());
            org.setRejectionReason(request.getRejectionReason());
            organizationRepository.save(org);
        }

        hrProfileRepository.save(hrProfile);
        recordApplicationAudit(target, coordinator, prev, request.getStatus(), request.getRemarks(), request.getRejectionReason());
        notifyApplicationDecision(target, target.getRole().name(), request);
        return toHrApplicationResponse(target);
    }

    // ==================== 3. COMPANY ADMIN -> AUTHORIZE OWN HR ====================

    @Override
    @Transactional(readOnly = true)
    public List<HrApplicationResponse> getCompanyHrRequests(Long companyAdminId) {
        HrProfile adminProfile = requireApprovedCompanyAdmin(companyAdminId);
        return hrProfileRepository.findByOrganizationId(adminProfile.getOrganization().getId()).stream()
                .filter(hr -> hr.getUser().getRole() == Role.HR)
                .map(hr -> toHrApplicationResponse(hr.getUser()))
                .toList();
    }

    @Override
    @Transactional
    public HrApplicationResponse authorizeCompanyHr(Long companyAdminId, Long hrUserId, HrAuthorizationRequest request) {
        HrProfile adminProfile = requireApprovedCompanyAdmin(companyAdminId);
        preventSelfApproval(companyAdminId, hrUserId);

        HrProfile hrProfile = hrProfileRepository.findByUserId(hrUserId)
                .orElseThrow(() -> new ResourceNotFoundException("HR profile not found"));

        if (!hrProfile.getOrganization().getId().equals(adminProfile.getOrganization().getId())) {
            throw new ForbiddenException("Company Admin can only manage HR users belonging to their own company");
        }
        if (hrProfile.getUser().getRole() != Role.HR) {
            throw new BadRequestException("Target user is not an HR member");
        }

        String prevAuth = String.valueOf(hrProfile.isCompanyAuthorized());
        hrProfile.setCompanyAuthorized(request.isCompanyAuthorized());
        hrProfile.setCanSearchCandidates(request.isCompanyAuthorized() && request.isCanSearchCandidates());
        hrProfile.setCanUploadOfferLetters(request.isCompanyAuthorized() && request.isCanUploadOfferLetters());
        hrProfile.setAuthorizationRemarks(request.getRemarks());
        hrProfile.setRejectionReason(request.getRejectionReason());
        hrProfile.setAuthorizedBy(adminProfile.getUser());
        hrProfileRepository.save(hrProfile);

        recordAudit(
                hrProfile.getUser(),
                null,
                adminProfile.getUser(),
                request.isCompanyAuthorized() ? VerificationAction.HR_AUTHORIZED : VerificationAction.HR_REVOKED,
                prevAuth,
                String.valueOf(request.isCompanyAuthorized()),
                request.getRemarks(),
                request.getRejectionReason()
        );

        notificationService.send(
                hrProfile.getUser(),
                NotificationType.SYSTEM,
                request.isCompanyAuthorized() ? "Company HR Authorization Granted" : "Company HR Authorization Revoked",
                "Company Admin updated your HR authorization. Search: "
                        + hrProfile.isCanSearchCandidates() + ", Offer Upload: " + hrProfile.isCanUploadOfferLetters()
        );

        return toHrApplicationResponse(hrProfile.getUser());
    }

    // ==================== 4. AUTHORIZED HR -> CANDIDATE ====================

    @Override
    @Transactional(readOnly = true)
    public List<CandidateApplicationResponse> getCandidateApplications(Long hrUserId) {
        requireAuthorizedHr(hrUserId);
        return userRepository.findByRole(Role.CANDIDATE).stream()
                .map(this::toCandidateApplicationResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CandidateApplicationResponse getCandidateApplicationDetail(Long hrUserId, Long candidateUserId) {
        requireAuthorizedHr(hrUserId);
        User candidate = getUser(candidateUserId);
        if (candidate.getRole() != Role.CANDIDATE) {
            throw new BadRequestException("Target user is not a candidate");
        }
        return toCandidateApplicationResponse(candidate);
    }

    @Override
    @Transactional
    public VerificationDocumentResponse reviewCandidateDocument(Long hrUserId, Long documentId, DocumentReviewRequest request) {
        User hr = requireAuthorizedHr(hrUserId);
        VerificationDocument doc = getDocument(documentId);
        if (doc.getTargetRole() != Role.CANDIDATE) {
            throw new ForbiddenException("HR can only verify Candidate documents");
        }
        return applyDocumentReview(hr, doc, request);
    }

    @Override
    @Transactional
    public CandidateApplicationResponse reviewCandidateApplication(
            Long hrUserId, Long candidateUserId, ApplicationReviewRequest request) {
        User hr = requireAuthorizedHr(hrUserId);
        preventSelfApproval(hrUserId, candidateUserId);

        User candidate = getUser(candidateUserId);
        if (candidate.getRole() != Role.CANDIDATE) {
            throw new BadRequestException("Target user is not a candidate");
        }

        CandidateProfile profile = candidateProfileRepository.findByUserId(candidateUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));

        String prev = profile.getApplicationStatus().name();
        profile.setApplicationStatus(request.getStatus());
        profile.setVerificationRemarks(request.getRemarks());
        profile.setRejectionReason(request.getRejectionReason());
        candidateProfileRepository.save(profile);

        recordApplicationAudit(candidate, hr, prev, request.getStatus(), request.getRemarks(), request.getRejectionReason());
        notifyApplicationDecision(candidate, "Candidate Verification", request);
        return toCandidateApplicationResponse(candidate);
    }

    // ==================== INTERNAL HELPERS ====================

    private VerificationDocumentResponse applyDocumentReview(
            User reviewer, VerificationDocument doc, DocumentReviewRequest request) {
        preventSelfApproval(reviewer.getId(), doc.getOwnerUser().getId());

        if ((request.getStatus() == DocumentStatus.REJECTED || request.getStatus() == DocumentStatus.RESUBMISSION_REQUIRED)
                && (request.getRejectionReason() == null || request.getRejectionReason().isBlank())) {
            throw new BadRequestException("Rejection reason is required when rejecting or requesting resubmission");
        }

        String previousStatus = doc.getStatus().name();
        doc.setStatus(request.getStatus());
        doc.setRemarks(request.getRemarks());
        doc.setRejectionReason(request.getRejectionReason());
        doc.setReviewedBy(reviewer);
        doc.setReviewedByRole(reviewer.getRole());
        doc.setReviewedAt(Instant.now());
        doc = documentRepository.save(doc);

        VerificationAction action = switch (request.getStatus()) {
            case VERIFIED -> VerificationAction.DOCUMENT_VERIFIED;
            case REJECTED -> VerificationAction.DOCUMENT_REJECTED;
            case RESUBMISSION_REQUIRED -> VerificationAction.RESUBMISSION_REQUESTED;
            default -> VerificationAction.VERIFICATION_STATUS_CHANGED;
        };

        recordAudit(doc.getOwnerUser(), doc.getId(), reviewer, action,
                previousStatus, request.getStatus().name(), request.getRemarks(), request.getRejectionReason());

        notificationService.send(
                doc.getOwnerUser(),
                NotificationType.SYSTEM,
                "Document " + doc.getDocumentType().getDisplayName() + " Updated",
                "Status changed to " + request.getStatus()
                        + (request.getRejectionReason() != null ? " | Reason: " + request.getRejectionReason() : "")
        );

        return toDocumentResponse(doc);
    }

    private List<DocumentType> resolveExpectedDocumentTypes(User user) {
        return switch (user.getRole()) {
            case PLACEMENT_COORDINATOR -> List.of(
                    DocumentType.PC_GOVERNMENT_ID,
                    DocumentType.PC_COLLEGE_ID_CARD,
                    DocumentType.PC_APPOINTMENT_LETTER,
                    DocumentType.PC_AUTHORIZATION_LETTER,
                    DocumentType.PC_OFFICIAL_EMAIL_PROOF,
                    DocumentType.PC_INSTITUTION_REGISTRATION_PROOF,
                    DocumentType.PC_PROFILE_PHOTO
            );
            case COMPANY_ADMIN -> List.of(
                    DocumentType.CA_CERTIFICATE_OF_INCORPORATION,
                    DocumentType.CA_COMPANY_PAN,
                    DocumentType.CA_GST_CERTIFICATE,
                    DocumentType.CA_GOVERNMENT_ID,
                    DocumentType.CA_COMPANY_AUTHORIZATION_LETTER,
                    DocumentType.CA_OFFICIAL_EMAIL_PROOF,
                    DocumentType.CA_REGISTERED_OFFICE_ADDRESS_PROOF
            );
            case HR -> List.of(
                    DocumentType.HR_GOVERNMENT_ID,
                    DocumentType.HR_EMPLOYEE_ID_CARD,
                    DocumentType.HR_APPOINTMENT_JOINING_LETTER,
                    DocumentType.HR_OFFICIAL_EMAIL_PROOF,
                    DocumentType.HR_PHOTOGRAPH,
                    DocumentType.HR_EMPLOYMENT_AUTHORIZATION_PROOF
            );
            case CANDIDATE -> {
                CandidateType type = candidateProfileRepository.findByUserId(user.getId())
                        .map(CandidateProfile::getCandidateType)
                        .orElse(CandidateType.FRESHER);
                if (type == CandidateType.FRESHER) {
                    yield List.of(
                            DocumentType.CAND_GOVERNMENT_ID,
                            DocumentType.CAND_TENTH_MARKSHEET,
                            DocumentType.CAND_TWELFTH_MARKSHEET,
                            DocumentType.CAND_GRADUATION_MARKSHEET,
                            DocumentType.CAND_GRADUATION_DEGREE,
                            DocumentType.CAND_POST_GRADUATION_CERT,
                            DocumentType.CAND_RESUME_CV,
                            DocumentType.CAND_PHOTOGRAPH
                    );
                }
                yield List.of(
                        DocumentType.CAND_GOVERNMENT_ID,
                        DocumentType.CAND_EDUCATIONAL_CERTIFICATES,
                        DocumentType.CAND_RESUME_CV,
                        DocumentType.CAND_EXPERIENCE_LETTER,
                        DocumentType.CAND_RELIEVING_LETTER,
                        DocumentType.CAND_PREVIOUS_OFFER_LETTER,
                        DocumentType.CAND_PREVIOUS_EMPLOYMENT_DETAILS,
                        DocumentType.CAND_UAN_EPFO_HISTORY
                );
            }
            case PLATFORM_ADMIN -> List.of();
        };
    }

    private User requireRole(Long userId, Role expected) {
        User user = getUser(userId);
        if (user.getRole() != expected) {
            throw new ForbiddenException("Access denied: requires " + expected);
        }
        return user;
    }

    private User requireApprovedCoordinator(Long coordinatorId) {
        User user = requireRole(coordinatorId, Role.PLACEMENT_COORDINATOR);
        PlacementCoordinatorProfile profile = coordinatorProfileRepository.findByUserId(coordinatorId)
                .orElseThrow(() -> new ForbiddenException("Placement Coordinator profile not found"));
        if (profile.getApplicationStatus() != ApplicationStatus.APPROVED) {
            throw new ForbiddenException("Only APPROVED Placement Coordinators can verify Company Admin or HR applications");
        }
        return user;
    }

    private HrProfile requireApprovedCompanyAdmin(Long companyAdminId) {
        requireRole(companyAdminId, Role.COMPANY_ADMIN);
        HrProfile profile = hrProfileRepository.findByUserId(companyAdminId)
                .orElseThrow(() -> new ForbiddenException("Company Admin profile not found"));
        if (profile.getApplicationStatus() != ApplicationStatus.APPROVED
                || profile.getOrganization().getStatus() != OrganizationStatus.VERIFIED) {
            throw new ForbiddenException("Company Admin and Organization must be APPROVED/VERIFIED before managing HR");
        }
        return profile;
    }

    private User requireAuthorizedHr(Long hrUserId) {
        User user = getUser(hrUserId);
        if (user.getRole() != Role.HR && user.getRole() != Role.COMPANY_ADMIN) {
            throw new ForbiddenException("Only authorized HR can verify candidates");
        }
        HrProfile profile = hrProfileRepository.findByUserId(hrUserId)
                .orElseThrow(() -> new ForbiddenException("HR profile not found"));
        if (profile.getApplicationStatus() != ApplicationStatus.APPROVED || !profile.isCompanyAuthorized()) {
            throw new ForbiddenException("Only approved and company-authorized HR can verify candidates");
        }
        return user;
    }

    private void assertCanViewTarget(User requester, User target) {
        if (requester.getId().equals(target.getId()) || requester.getRole() == Role.PLATFORM_ADMIN) {
            return;
        }
        if (requester.getRole() == Role.PLACEMENT_COORDINATOR
                && (target.getRole() == Role.COMPANY_ADMIN || target.getRole() == Role.HR)) {
            requireApprovedCoordinator(requester.getId());
            return;
        }
        if (requester.getRole() == Role.COMPANY_ADMIN && target.getRole() == Role.HR) {
            HrProfile adminProfile = requireApprovedCompanyAdmin(requester.getId());
            HrProfile hrProfile = hrProfileRepository.findByUserId(target.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("HR profile not found"));
            if (adminProfile.getOrganization().getId().equals(hrProfile.getOrganization().getId())) {
                return;
            }
        }
        if ((requester.getRole() == Role.HR || requester.getRole() == Role.COMPANY_ADMIN)
                && target.getRole() == Role.CANDIDATE) {
            requireAuthorizedHr(requester.getId());
            return;
        }
        throw new ForbiddenException("You do not have permission to view this user's verification records");
    }

    private void preventSelfApproval(Long actorId, Long targetUserId) {
        if (actorId.equals(targetUserId)) {
            throw new ForbiddenException("No user can verify or approve their own application or documents");
        }
    }

    private void recordApplicationAudit(
            User target, User actor, String prev, ApplicationStatus next, String remarks, String rejectionReason) {
        VerificationAction action = switch (next) {
            case APPROVED -> VerificationAction.APPLICATION_APPROVED;
            case REJECTED -> VerificationAction.APPLICATION_REJECTED;
            case RESUBMISSION_REQUIRED -> VerificationAction.RESUBMISSION_REQUESTED;
            default -> VerificationAction.VERIFICATION_STATUS_CHANGED;
        };
        recordAudit(target, null, actor, action, prev, next.name(), remarks, rejectionReason);
    }

    private void recordAudit(
            User target, Long documentId, User actor, VerificationAction action,
            String previousStatus, String newStatus, String remarks, String rejectionReason) {
        auditLogRepository.save(VerificationAuditLog.builder()
                .targetUser(target)
                .documentId(documentId)
                .actor(actor)
                .actorRole(actor.getRole())
                .action(action)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .remarks(remarks)
                .rejectionReason(rejectionReason)
                .build());
    }

    private void notifyApplicationDecision(User target, String roleLabel, ApplicationReviewRequest request) {
        notificationService.send(
                target,
                NotificationType.SYSTEM,
                roleLabel + " Verification: " + request.getStatus(),
                "Your verification application status is now " + request.getStatus()
                        + (request.getRejectionReason() != null ? " | Reason: " + request.getRejectionReason() : "")
        );
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private VerificationDocument getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Verification document not found"));
    }

    private CoordinatorApplicationResponse toCoordinatorResponse(User u) {
        PlacementCoordinatorProfile p = coordinatorProfileRepository.findByUserId(u.getId()).orElse(null);
        List<VerificationDocumentResponse> docs = documentRepository
                .findByOwnerUserIdAndCurrentVersionTrueOrderByDocumentTypeAsc(u.getId())
                .stream().map(this::toDocumentResponse).toList();
        return CoordinatorApplicationResponse.builder()
                .userId(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .contactNumber(p != null ? p.getContactNumber() : null)
                .personalEmail(p != null ? p.getPersonalEmail() : null)
                .collegeName(p != null ? p.getCollegeName() : null)
                .officialCollegeEmail(p != null ? p.getOfficialCollegeEmail() : null)
                .employeeId(p != null ? p.getEmployeeId() : null)
                .applicationStatus(p != null ? p.getApplicationStatus() : ApplicationStatus.PENDING)
                .verificationRemarks(p != null ? p.getVerificationRemarks() : null)
                .rejectionReason(p != null ? p.getRejectionReason() : null)
                .documents(docs)
                .build();
    }

    private HrApplicationResponse toHrApplicationResponse(User u) {
        HrProfile p = hrProfileRepository.findByUserId(u.getId()).orElse(null);
        List<VerificationDocumentResponse> docs = documentRepository
                .findByOwnerUserIdAndCurrentVersionTrueOrderByDocumentTypeAsc(u.getId())
                .stream().map(this::toDocumentResponse).toList();
        return HrApplicationResponse.builder()
                .userId(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .role(u.getRole().name())
                .organizationId(p != null ? p.getOrganization().getId() : null)
                .organizationName(p != null ? p.getOrganization().getName() : null)
                .organizationStatus(p != null ? p.getOrganization().getStatus().name() : null)
                .designation(p != null ? p.getDesignation() : null)
                .applicationStatus(p != null ? p.getApplicationStatus() : ApplicationStatus.PENDING)
                .verifiedHr(p != null && p.isVerifiedHr())
                .companyAuthorized(p != null && p.isCompanyAuthorized())
                .canSearchCandidates(p != null && p.isCanSearchCandidates())
                .canUploadOfferLetters(p != null && p.isCanUploadOfferLetters())
                .authorizationRemarks(p != null ? p.getAuthorizationRemarks() : null)
                .rejectionReason(p != null ? p.getRejectionReason() : null)
                .documents(docs)
                .build();
    }

    private CandidateApplicationResponse toCandidateApplicationResponse(User u) {
        CandidateProfile p = candidateProfileRepository.findByUserId(u.getId()).orElse(null);
        List<VerificationDocumentResponse> docs = documentRepository
                .findByOwnerUserIdAndCurrentVersionTrueOrderByDocumentTypeAsc(u.getId())
                .stream().map(this::toDocumentResponse).toList();
        return CandidateApplicationResponse.builder()
                .userId(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .phone(p != null ? p.getPhone() : null)
                .university(p != null ? p.getUniversity() : null)
                .degree(p != null ? p.getDegree() : null)
                .graduationYear(p != null ? p.getGraduationYear() : null)
                .candidateType(p != null ? p.getCandidateType() : CandidateType.FRESHER)
                .applicationStatus(p != null ? p.getApplicationStatus() : ApplicationStatus.PENDING)
                .verificationRemarks(p != null ? p.getVerificationRemarks() : null)
                .rejectionReason(p != null ? p.getRejectionReason() : null)
                .documents(docs)
                .build();
    }

    private VerificationDocumentResponse toDocumentResponse(VerificationDocument d) {
        return VerificationDocumentResponse.builder()
                .id(d.getId())
                .ownerUserId(d.getOwnerUser().getId())
                .ownerName(d.getOwnerUser().getFullName())
                .targetRole(d.getTargetRole())
                .documentType(d.getDocumentType())
                .documentDisplayName(d.getDocumentType().getDisplayName())
                .versionNumber(d.getVersionNumber())
                .currentVersion(d.isCurrentVersion())
                .fileName(d.getFileName())
                .contentType(d.getContentType())
                .fileSizeBytes(d.getFileSizeBytes())
                .sha256Hash(d.getSha256Hash())
                .ocrExtractedText(d.getOcrExtractedText())
                .ocrExtractedFieldsJson(d.getOcrExtractedFieldsJson())
                .ocrMismatchFlag(d.isOcrMismatchFlag())
                .duplicateFlag(d.isDuplicateFlag())
                .suspiciousFlag(d.isSuspiciousFlag())
                .flagReason(d.getFlagReason())
                .status(d.getStatus())
                .remarks(d.getRemarks())
                .rejectionReason(d.getRejectionReason())
                .reviewedById(d.getReviewedBy() != null ? d.getReviewedBy().getId() : null)
                .reviewedByRole(d.getReviewedByRole())
                .reviewedAt(d.getReviewedAt())
                .expiresAt(d.getExpiresAt())
                .createdAt(d.getCreatedAt())
                .build();
    }

    private VerificationAuditLogResponse toAuditResponse(VerificationAuditLog a) {
        return VerificationAuditLogResponse.builder()
                .id(a.getId())
                .targetUserId(a.getTargetUser().getId())
                .documentId(a.getDocumentId())
                .actorId(a.getActor().getId())
                .actorName(a.getActor().getFullName())
                .actorRole(a.getActorRole())
                .action(a.getAction())
                .previousStatus(a.getPreviousStatus())
                .newStatus(a.getNewStatus())
                .remarks(a.getRemarks())
                .rejectionReason(a.getRejectionReason())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
