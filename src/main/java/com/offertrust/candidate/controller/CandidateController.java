package com.offertrust.candidate.controller;

import com.offertrust.candidate.dto.CandidateProfileRequest;
import com.offertrust.candidate.dto.CandidateProfileResponse;
import com.offertrust.candidate.dto.ConsentRequest;
import com.offertrust.candidate.dto.ConsentResponse;
import com.offertrust.candidate.service.CandidateService;
import com.offertrust.core.dto.ApiResponse;
import com.offertrust.core.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/candidates")
@RequiredArgsConstructor
@Tag(name = "Candidate Portal", description = "Candidate profile and HR consent management")
public class CandidateController {

    private final CandidateService candidateService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Get current candidate's profile and privacy settings")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(candidateService.getProfile(principal.getId())));
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Update candidate profile and default HR visibility preferences")
    public ResponseEntity<ApiResponse<CandidateProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CandidateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated",
                candidateService.updateProfile(principal.getId(), request)));
    }

    @PostMapping("/me/consents")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Grant or update organization-specific consent for HR offer/compensation checks")
    public ResponseEntity<ApiResponse<ConsentResponse>> upsertConsent(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ConsentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Consent updated",
                candidateService.upsertConsent(principal.getId(), request)));
    }

    @GetMapping("/me/consents")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "List all organization consents configured by the candidate")
    public ResponseEntity<ApiResponse<List<ConsentResponse>>> getMyConsents(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(candidateService.getConsents(principal.getId())));
    }
}
