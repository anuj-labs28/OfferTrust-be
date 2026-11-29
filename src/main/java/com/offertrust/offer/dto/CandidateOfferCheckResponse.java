package com.offertrust.offer.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class CandidateOfferCheckResponse {
    private String candidateEmail;
    private boolean holdsVerifiedOffer;
    private long verifiedOfferCount;
    private boolean compensationShared;
    private List<AuthorizedCompensationSummary> authorizedOffers;

    @Data
    @Builder
    public static class AuthorizedCompensationSummary {
        private String offerCode;
        private String organizationName;
        private String roleTitle;
        private BigDecimal ctcAmount;
        private BigDecimal fixedComponent;
        private BigDecimal variableComponent;
        private String currency;
        private String offerStatus;
    }
}
