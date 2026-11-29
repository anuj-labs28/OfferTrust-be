package com.offertrust.verification.service;

import com.offertrust.verification.dto.*;
import com.offertrust.verification.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface VerificationService {

    // Checklist & Upload (All Roles)
    List<DocumentChecklistItemResponse> getMyChecklist(Long userId);
    VerificationDocumentResponse uploadDocument(Long userId, DocumentType documentType, MultipartFile file, LocalDate expiresAt);
    List<VerificationDocumentResponse> getMyDocuments(Long userId);
    List<VerificationDocumentResponse> getDocumentVersions(Long requesterId, Long targetUserId, DocumentType documentType);
    List<VerificationAuditLogResponse> getAuditHistory(Long requesterId, Long targetUserId);

    // 1. Super Admin -> Placement Coordinator
    List<CoordinatorApplicationResponse> getCoordinatorApplications();
    VerificationDocumentResponse reviewCoordinatorDocument(Long adminId, Long documentId, DocumentReviewRequest request);
    CoordinatorApplicationResponse reviewCoordinatorApplication(Long adminId, Long coordinatorUserId, ApplicationReviewRequest request);

    // 2. Placement Coordinator -> Company Admin & HR
    List<HrApplicationResponse> getCompanyAdminAndHrApplications(Long coordinatorId);
    VerificationDocumentResponse reviewCompanyOrHrDocument(Long coordinatorId, Long documentId, DocumentReviewRequest request);
    HrApplicationResponse reviewCompanyOrHrApplication(Long coordinatorId, Long targetUserId, ApplicationReviewRequest request);

    // 3. Company Admin -> Authorize / Manage Own Company HR
    List<HrApplicationResponse> getCompanyHrRequests(Long companyAdminId);
    HrApplicationResponse authorizeCompanyHr(Long companyAdminId, Long hrUserId, HrAuthorizationRequest request);

    // 4. Authorized HR -> Candidate
    List<CandidateApplicationResponse> getCandidateApplications(Long hrUserId);
    CandidateApplicationResponse getCandidateApplicationDetail(Long hrUserId, Long candidateUserId);
    VerificationDocumentResponse reviewCandidateDocument(Long hrUserId, Long documentId, DocumentReviewRequest request);
    CandidateApplicationResponse reviewCandidateApplication(Long hrUserId, Long candidateUserId, ApplicationReviewRequest request);
}
