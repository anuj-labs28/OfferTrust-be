package com.offertrust.fraud.dto;

import com.offertrust.fraud.enums.BlacklistTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FraudReportRequest {
    private Long offerId;

    @NotNull(message = "Target type is required")
    private BlacklistTargetType targetType;

    @NotNull(message = "Target entity ID is required")
    private Long targetEntityId;

    @NotBlank(message = "Reason is required")
    private String reason;

    @NotBlank(message = "Evidence details are required")
    private String evidenceDetails;
}
