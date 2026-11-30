package com.offertrust.offer.controller;

import com.offertrust.core.dto.ApiResponse;
import com.offertrust.core.security.UserPrincipal;
import com.offertrust.offer.dto.*;
import com.offertrust.offer.service.OfferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/offers")
@RequiredArgsConstructor
@Tag(name = "Offers & Verification", description = "Offer issuance, candidate upload, verification, status tracking, audit trail, and HR consent checks")
public class OfferController {

    private final OfferService offerService;

    @PostMapping(value = "/issue", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Issue an official offer letter as a verified organization HR")
    public ResponseEntity<ApiResponse<OfferResponse>> issueOffer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestPart("offer") IssueOfferRequest request,
            @RequestPart(value = "document", required = false) MultipartFile document) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Offer issued successfully",
                        offerService.issueOfficialOffer(principal.getId(), request, document)));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Upload an offer letter as a candidate for verification")
    public ResponseEntity<ApiResponse<OfferResponse>> uploadCandidateOffer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestPart("offer") UploadOfferRequest request,
            @RequestPart("document") MultipartFile document) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Offer letter uploaded for verification",
                        offerService.uploadCandidateOffer(principal.getId(), request, document)));
    }

    @PatchMapping("/{offerId}/verify")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN', 'PLATFORM_ADMIN')")
    @Operation(summary = "Verify or reject an offer letter")
    public ResponseEntity<ApiResponse<OfferResponse>> verifyOffer(
            @PathVariable Long offerId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody VerifyOfferRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Offer verification updated",
                offerService.verifyOffer(offerId, principal.getId(), request)));
    }

    @PatchMapping("/{offerId}/status")
    @PreAuthorize("hasAnyRole('CANDIDATE', 'HR', 'COMPANY_ADMIN', 'PLATFORM_ADMIN')")
    @Operation(summary = "Update offer lifecycle status (Offered, Accepted, Declined, Withdrawn, Joined)")
    public ResponseEntity<ApiResponse<OfferResponse>> updateOfferStatus(
            @PathVariable Long offerId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateOfferStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Offer status updated",
                offerService.updateOfferStatus(offerId, principal.getId(), request)));
    }

    @GetMapping("/my-offers")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Get all offers for the authenticated candidate")
    public ResponseEntity<ApiResponse<List<OfferResponse>>> getMyOffers(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getCandidateOffers(principal.getId())));
    }

    @GetMapping("/organization")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN')")
    @Operation(summary = "Get all offers associated with the HR's organization")
    public ResponseEntity<ApiResponse<List<OfferResponse>>> getOrganizationOffers(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getOrganizationOffers(principal.getId())));
    }

    @GetMapping("/verify-code/{offerCode}")
    @Operation(summary = "Publicly verify an offer's authenticity by its unique Offer Code (e.g. OT-2026-XXXXXXXX)")
    public ResponseEntity<ApiResponse<OfferResponse>> verifyByCode(@PathVariable String offerCode) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.verifyByOfferCode(offerCode)));
    }

    @GetMapping("/{offerId}/audit-trail")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get digital audit trail for an offer (scoped by ownership)")
    public ResponseEntity<ApiResponse<List<OfferAuditLogResponse>>> getAuditTrail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long offerId) {
        return ResponseEntity.ok(ApiResponse.ok(offerService.getOfferAuditTrail(offerId, principal.getId())));
    }

    @GetMapping("/hr/check-candidate")
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN')")
    @Operation(summary = "Check whether a candidate holds another verified offer & view authorized compensation")
    public ResponseEntity<ApiResponse<CandidateOfferCheckResponse>> checkCandidateOffers(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam String candidateEmail) {
        return ResponseEntity.ok(ApiResponse.ok(
                offerService.checkCandidateOffersForHr(principal.getId(), candidateEmail)));
    }
}
