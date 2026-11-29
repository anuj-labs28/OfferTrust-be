package com.offertrust.dashboard.controller;

import com.offertrust.core.dto.ApiResponse;
import com.offertrust.dashboard.dto.PlacementDashboardResponse;
import com.offertrust.dashboard.dto.TransparencyStatsResponse;
import com.offertrust.dashboard.service.TransparencyDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Transparency & Analytics", description = "Anonymized compensation benchmarks and placement/admin dashboards")
public class DashboardController {

    private final TransparencyDashboardService dashboardService;

    @GetMapping("/transparency/public")
    @Operation(summary = "Get anonymized verified offer benchmarks by company and role (no confidential PII)")
    public ResponseEntity<ApiResponse<TransparencyStatsResponse>> getPublicTransparency() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getPublicTransparencyStats()));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAnyRole('PLACEMENT_COORDINATOR', 'PLATFORM_ADMIN')")
    @Operation(summary = "Get placement coordinator & platform admin summary metrics")
    public ResponseEntity<ApiResponse<PlacementDashboardResponse>> getAdminDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getPlacementAndAdminDashboard()));
    }
}
