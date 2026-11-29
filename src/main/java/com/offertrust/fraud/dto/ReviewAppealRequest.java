package com.offertrust.fraud.dto;

import com.offertrust.fraud.enums.AppealStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReviewAppealRequest {
    @NotNull(message = "Appeal status is required")
    private AppealStatus status;
    private String decisionNotes;
}
