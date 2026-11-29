package com.offertrust.verification.dto;

import com.offertrust.verification.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationReviewRequest {
    @NotNull(message = "Application status is required")
    private ApplicationStatus status;
    private String remarks;
    private String rejectionReason;
}
