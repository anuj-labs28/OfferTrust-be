package com.offertrust.offer.dto;

import com.offertrust.offer.enums.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VerifyOfferRequest {
    @NotNull(message = "Verification status is required")
    private VerificationStatus verificationStatus;

    private String remarks;
}
