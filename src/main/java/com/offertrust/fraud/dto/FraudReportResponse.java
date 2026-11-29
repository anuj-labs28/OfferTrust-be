package com.offertrust.fraud.dto;

import com.offertrust.fraud.enums.BlacklistTargetType;
import com.offertrust.fraud.enums.FraudReportStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class FraudReportResponse {
    private Long id;
    private Long reportedById;
    private String reportedByName;
    private Long offerId;
    private BlacklistTargetType targetType;
    private Long targetEntityId;
    private String reason;
    private String evidenceDetails;
    private FraudReportStatus status;
    private String resolutionNotes;
    private Instant createdAt;
}
