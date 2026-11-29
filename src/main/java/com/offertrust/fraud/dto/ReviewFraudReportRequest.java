package com.offertrust.fraud.dto;

import com.offertrust.fraud.enums.FraudReportStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewFraudReportRequest {
    @NotNull(message = "Status is required")
    private FraudReportStatus status;
    private boolean blacklistTarget;
    private String resolutionNotes;
}
