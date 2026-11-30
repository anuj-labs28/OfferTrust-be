package com.offertrust.offer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class UploadOfferRequest {
    @NotNull(message = "Target Organization ID is required")
    private Long organizationId;

    @Size(max = 160)
    private String externalCompanyName;

    private String roleTitle;

    @DecimalMin(value = "0.0")
    private BigDecimal ctcAmount;

    @DecimalMin(value = "0.0")
    private BigDecimal fixedComponent;

    @DecimalMin(value = "0.0")
    private BigDecimal variableComponent;

    private String currency = "INR";
    private String workLocation;
    private LocalDate joiningDate;
    private LocalDate expiryDate;
}
