package com.offertrust.verification.controller;

import com.offertrust.core.dto.ApiResponse;
import com.offertrust.core.security.UserPrincipal;
import com.offertrust.verification.dto.*;
import com.offertrust.verification.enums.DocumentType;
import com.offertrust.verification.service.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/verification")
@RequiredArgsConstructor
@Tag(name = "Document Verification Workflow", description = "Role-based document collection, OCR review, multi-tier approval chain, HR authorization, and audit logs")
public class VerificationController {

    private final VerificationService verificationService;

    // ==================== SELF-SERVICE (ALL AUTHENTICATED ROLES) ====================

    @GetMapping("/checklist")
    @Operation(summary = "Get role-specific required and optional document checklist with current statuses")
    public ResponseEntity<ApiResponse<List<DocumentChecklistItemResponse>>> getMyChecklist(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(verificationService.getMyChecklist(principal.getId())));
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload or resubmit a verification document (PDF, JPG, JPEG, PNG) with OCR & duplicate check")
    public ResponseEntity<ApiResponse<VerificationDocumentResponse>> uploadDocument(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("documentType") DocumentType documentType,
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "expiresAt", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiresAt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded for verification",
                        verificationService.uploadDocument(principal.getId(), documentType, file, expiresAt)));
    }

    @GetMapping("/documents/my")
    @Operation(summary = "List current versions of documents uploaded by the authenticated user")
    public ResponseEntity<ApiResponse<List<VerificationDocumentResponse>>> getMyDocuments(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(verificationService.getMyDocuments(principal.getId())));
    }

    @GetMapping("/users/{targetUserId}/documents/{documentType}/versions")
    @Operation(summary = "View all uploaded versions of a specific document (with authorized scope check)")
    public ResponseEntity<ApiResponse<List<VerificationDocumentResponse>>> getDocumentVersions(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long targetUserId,
            @PathVariable DocumentType documentType) {
        return ResponseEntity.ok(ApiResponse.ok(
                verificationService.getDocumentVersions(principal.getId(), targetUserId, documentType)));
    }

    @GetMapping("/users/{targetUserId}/audit-history")
    @Operation(summary = "View verification audit history for a user (with authorized scope check)")
    public ResponseEntity<ApiResponse<List<VerificationAuditLogResponse>>> getAuditHistory(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long targetUserId) {
        return ResponseEntity.ok(ApiResponse.ok(
                verificationService.getAuditHistory(principal.getId(), targetUserId)));
    }

    // ==================== 1. SUPER ADMIN -> PLACEMENT COORDINATOR ====================

    @GetMapping("/admin/coordinators")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Super Admin: List all Placement Coordinator applications and their uploaded documents")
    public ResponseEntity<ApiResponse<List<CoordinatorApplicationResponse>>> getCoordinatorApplications() {
        return ResponseEntity.ok(ApiResponse.ok(verificationService.getCoordinatorApplications()));
    }

    @PatchMapping("/admin/coordinators/documents/{documentId}/review")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Super Admin: Verify, reject, or request resubmission on a Placement Coordinator document")
    public ResponseEntity<ApiResponse<VerificationDocumentResponse>> reviewCoordinatorDocument(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long documentId,
            @Valid @RequestBody DocumentReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Coordinator document reviewed",
                verificationService.reviewCoordinatorDocument(principal.getId(), documentId, request)));
    }

    @PatchMapping("/admin/coordinators/{coordinatorUserId}/review")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Super Admin: Approve, reject, suspend, or request resubmission for a Placement Coordinator")
    public ResponseEntity<ApiResponse<CoordinatorApplicationResponse>> reviewCoordinatorApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long coordinatorUserId,
            @Valid @RequestBody ApplicationReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Coordinator application reviewed",
                verificationService.reviewCoordinatorApplication(principal.getId(), coordinatorUserId, request)));
    }

    // ==================== 2. PLACEMENT COORDINATOR -> COMPANY ADMIN & HR ====================

    @GetMapping("/coordinator/company-hr")
    @PreAuthorize("hasRole('PLACEMENT_COORDINATOR')")
    @Operation(summary = "Approved Placement Coordinator: List Company Admin and HR applications with documents")
    public ResponseEntity<ApiResponse<List<HrApplicationResponse>>> getCompanyAdminAndHrApplications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(
                verificationService.getCompanyAdminAndHrApplications(principal.getId())));
    }

    @PatchMapping("/coordinator/documents/{documentId}/review")
    @PreAuthorize("hasRole('PLACEMENT_COORDINATOR')")
    @Operation(summary = "Approved Placement Coordinator: Review a Company Admin or HR document")
    public ResponseEntity<ApiResponse<VerificationDocumentResponse>> reviewCompanyOrHrDocument(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long documentId,
            @Valid @RequestBody DocumentReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company/HR document reviewed",
                verificationService.reviewCompanyOrHrDocument(principal.getId(), documentId, request)));
    }

    @PatchMapping("/coordinator/users/{targetUserId}/review")
    @PreAuthorize("hasRole('PLACEMENT_COORDINATOR')")
    @Operation(summary = "Approved Placement Coordinator: Approve, reject, or request resubmission for Company Admin or HR")
    public ResponseEntity<ApiResponse<HrApplicationResponse>> reviewCompanyOrHrApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long targetUserId,
            @Valid @RequestBody ApplicationReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Company/HR application reviewed",
                verificationService.reviewCompanyOrHrApplication(principal.getId(), targetUserId, request)));
    }

    // ==================== 3. COMPANY ADMIN -> AUTHORIZE OWN HR ====================

    @GetMapping("/company-admin/hrs")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(summary = "Company Admin: View HR registration requests for own company")
    public ResponseEntity<ApiResponse<List<HrApplicationResponse>>> getCompanyHrRequests(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(verificationService.getCompanyHrRequests(principal.getId())));
    }

    @PatchMapping("/company-admin/hrs/{hrUserId}/authorize")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(summary = "Company Admin: Authorize/revoke HR and grant candidate search & offer upload permissions")
    public ResponseEntity<ApiResponse<HrApplicationResponse>> authorizeCompanyHr(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long hrUserId,
            @Valid @RequestBody HrAuthorizationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("HR authorization updated",
                verificationService.authorizeCompanyHr(principal.getId(), hrUserId, request)));
    }

    // ==================== 4. AUTHORIZED HR -> CANDIDATE ====================

    @GetMapping("/hr/candidates")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN')")
    @Operation(summary = "Authorized HR: List candidate applications with profiles and documents")
    public ResponseEntity<ApiResponse<List<CandidateApplicationResponse>>> getCandidateApplications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(verificationService.getCandidateApplications(principal.getId())));
    }

    @GetMapping("/hr/candidates/{candidateUserId}")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN')")
    @Operation(summary = "Authorized HR: View detailed candidate profile and uploaded documents")
    public ResponseEntity<ApiResponse<CandidateApplicationResponse>> getCandidateDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long candidateUserId) {
        return ResponseEntity.ok(ApiResponse.ok(
                verificationService.getCandidateApplicationDetail(principal.getId(), candidateUserId)));
    }

    @PatchMapping("/hr/candidates/documents/{documentId}/review")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN')")
    @Operation(summary = "Authorized HR: Verify, reject, or request resubmission on a candidate document")
    public ResponseEntity<ApiResponse<VerificationDocumentResponse>> reviewCandidateDocument(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long documentId,
            @Valid @RequestBody DocumentReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Candidate document reviewed",
                verificationService.reviewCandidateDocument(principal.getId(), documentId, request)));
    }

    @PatchMapping("/hr/candidates/{candidateUserId}/review")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN')")
    @Operation(summary = "Authorized HR: Approve, reject, or request resubmission on a candidate application")
    public ResponseEntity<ApiResponse<CandidateApplicationResponse>> reviewCandidateApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long candidateUserId,
            @Valid @RequestBody ApplicationReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Candidate application reviewed",
                verificationService.reviewCandidateApplication(principal.getId(), candidateUserId, request)));
    }
}
