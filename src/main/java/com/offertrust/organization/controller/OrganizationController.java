package com.offertrust.organization.controller;

import com.offertrust.core.dto.ApiResponse;
import com.offertrust.core.security.UserPrincipal;
import com.offertrust.organization.dto.OrganizationRequest;
import com.offertrust.organization.dto.OrganizationResponse;
import com.offertrust.organization.dto.VerifyOrganizationRequest;
import com.offertrust.organization.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
@Tag(name = "Organizations & HR", description = "Company onboarding, verification, and HR identity verification")
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('HR', 'COMPANY_ADMIN', 'PLATFORM_ADMIN')")
    @Operation(summary = "Register a new company/organization for verification")
    public ResponseEntity<ApiResponse<OrganizationResponse>> registerOrganization(
            @Valid @RequestBody OrganizationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Organization registered and pending verification",
                        organizationService.registerOrganization(request)));
    }

    @GetMapping("/verified")
    @Operation(summary = "List all verified organizations (public)")
    public ResponseEntity<ApiResponse<List<OrganizationResponse>>> getVerifiedOrganizations() {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.getVerifiedOrganizations()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'PLACEMENT_COORDINATOR')")
    @Operation(summary = "List all organizations regardless of status (Admin / Placement Coordinator)")
    public ResponseEntity<ApiResponse<List<OrganizationResponse>>> getAllOrganizations() {
        return ResponseEntity.ok(ApiResponse.ok(organizationService.getAllOrganizations()));
    }

    @PatchMapping("/{organizationId}/verify")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'PLACEMENT_COORDINATOR')")
    @Operation(summary = "Verify, suspend, or blacklist an organization (Platform Admin / Placement Coordinator)")
    public ResponseEntity<ApiResponse<OrganizationResponse>> verifyOrganization(
            @PathVariable Long organizationId,
            @Valid @RequestBody VerifyOrganizationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Organization status updated",
                organizationService.verifyOrganization(organizationId, request, principal.getId())));
    }

    @PatchMapping("/hr/{hrUserId}/verify")
    @PreAuthorize("hasAnyRole('COMPANY_ADMIN', 'PLATFORM_ADMIN')")
    @Operation(summary = "Verify an HR representative's identity")
    public ResponseEntity<ApiResponse<Void>> verifyHrMember(
            @PathVariable Long hrUserId,
            @AuthenticationPrincipal UserPrincipal principal) {
        organizationService.verifyHrMember(hrUserId, principal.getId());
        return ResponseEntity.ok(ApiResponse.ok("HR member verified", null));
    }
}
