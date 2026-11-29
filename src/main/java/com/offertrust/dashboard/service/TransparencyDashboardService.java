package com.offertrust.dashboard.service;

import com.offertrust.dashboard.dto.PlacementDashboardResponse;
import com.offertrust.dashboard.dto.TransparencyStatsResponse;

public interface TransparencyDashboardService {
    TransparencyStatsResponse getPublicTransparencyStats();
    PlacementDashboardResponse getPlacementAndAdminDashboard();
}
