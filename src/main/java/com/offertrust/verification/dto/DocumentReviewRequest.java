package com.offertrust.verification.dto;

import com.offertrust.verification.enums.DocumentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DocumentReviewRequest {
    @NotNull(message = "Document status is required")
    private DocumentStatus status;
    private String remarks;
    private String rejectionReason;
}
