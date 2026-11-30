package com.offertrust.offer.dto;

import com.offertrust.offer.enums.OfferStatus;
import com.offertrust.offer.enums.VerificationStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Data
@Builder
public class OfferResponse {
    private Long id;
    private String offerCode;
    private Long candidateId;
    private String candidateName;
    private String candidateEmail;
    private Long organizationId;
    private String organizationName;
    private String roleTitle;
    private BigDecimal ctcAmount;
    private BigDecimal fixedComponent;
    private BigDecimal variableComponent;
    private String currency;
    private String workLocation;
    private LocalDate joiningDate;
    private LocalDate expiryDate;
    private OfferStatus offerStatus;
    private VerificationStatus verificationStatus;
    private boolean candidateSubmitted;
    private String externalCompanyName;
    private String ocrExtractedText;
    private boolean duplicateFlagged;
    private boolean suspiciousFlagged;
    private int fraudRiskScore;
    private String fraudRiskRemarks;
    private String documentHash;
    private String verificationRemarks;
    private Instant createdAt;
    private Instant updatedAt;
}
