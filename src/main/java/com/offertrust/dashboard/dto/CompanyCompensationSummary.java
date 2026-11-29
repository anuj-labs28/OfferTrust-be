package com.offertrust.dashboard.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CompanyCompensationSummary {
    private Long organizationId;
    private String organizationName;
    private String roleTitle;
    private long verifiedOfferCount;
    private BigDecimal minCtc;
    private BigDecimal maxCtc;
    private BigDecimal avgCtc;
    private String currency;
}
