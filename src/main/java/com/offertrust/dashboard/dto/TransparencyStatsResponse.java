package com.offertrust.dashboard.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class TransparencyStatsResponse {
    private long totalVerifiedOffers;
    private long totalVerifiedOrganizations;
    private List<CompanyCompensationSummary> companyRoleBenchmarks;
}
