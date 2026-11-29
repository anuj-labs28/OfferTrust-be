package com.offertrust.dashboard.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class PlacementDashboardResponse {
    private long totalOffers;
    private long verifiedOffers;
    private long pendingVerificationOffers;
    private long rejectedOffers;
    private long duplicateFlaggedOffers;
    private long totalOpenFraudReports;
    private long activeBlacklistCount;
    private Map<String, Long> offersByStatus;
}
