package com.offertrust.offer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class IssueOfferRequest {
    @NotBlank(message = "Candidate email is required")
    @Email
    private String candidateEmail;

    @NotBlank(message = "Role title is required")
    private String roleTitle;

    @NotNull(message = "CTC amount is required")
    @DecimalMin(value = "0.0", inclusive = false)
    private BigDecimal ctcAmount;

    @NotNull(message = "Fixed component is required")
    @DecimalMin(value = "0.0")
    private BigDecimal fixedComponent;

    @NotNull(message = "Variable component is required")
    @DecimalMin(value = "0.0")
    private BigDecimal variableComponent;

    private String currency = "INR";
    private String workLocation;
    private LocalDate joiningDate;
    private LocalDate expiryDate;
}
