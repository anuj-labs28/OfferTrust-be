package com.offertrust.fraud.controller;

import com.offertrust.core.dto.ApiResponse;
import com.offertrust.core.security.UserPrincipal;
import com.offertrust.fraud.dto.*;
import com.offertrust.fraud.service.FraudAndBlacklistService;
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
@RequestMapping("/api/v1/fraud")
@RequiredArgsConstructor
@Tag(name = "Fraud & Blacklist", description = "Fraud reporting, investigation, blacklisting, and appeals")
public class FraudBlacklistController {

    private final FraudAndBlacklistService fraudService;

    @PostMapping("/reports")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Report a fake or misleading offer / stakeholder")
    public ResponseEntity<ApiResponse<FraudReportResponse>> submitReport(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody FraudReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Fraud report submitted",
                        fraudService.submitFraudReport(principal.getId(), request)));
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'PLACEMENT_COORDINATOR')")
    @Operation(summary = "List all fraud reports for investigation")
    public ResponseEntity<ApiResponse<List<FraudReportResponse>>> getAllReports() {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.getAllFraudReports()));
    }

    @PatchMapping("/reports/{reportId}/review")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Review a fraud report and optionally blacklist the target")
    public ResponseEntity<ApiResponse<FraudReportResponse>> reviewReport(
            @PathVariable Long reportId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReviewFraudReportRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Fraud report reviewed",
                fraudService.reviewFraudReport(reportId, principal.getId(), request)));
    }

    @GetMapping("/blacklist")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List active blacklist entries")
    public ResponseEntity<ApiResponse<List<BlacklistEntryResponse>>> getActiveBlacklist() {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.getActiveBlacklist()));
    }

    @PostMapping("/appeals")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Submit an appeal against an active blacklist entry")
    public ResponseEntity<ApiResponse<AppealResponse>> submitAppeal(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AppealRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Appeal submitted",
                        fraudService.submitAppeal(principal.getId(), request)));
    }

    @PatchMapping("/appeals/{appealId}/review")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    @Operation(summary = "Approve or reject a blacklist appeal")
    public ResponseEntity<ApiResponse<AppealResponse>> reviewAppeal(
            @PathVariable Long appealId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReviewAppealRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Appeal reviewed",
                fraudService.reviewAppeal(appealId, principal.getId(), request)));
    }
}
