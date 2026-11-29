package com.offertrust.fraud.dto;

import com.offertrust.fraud.enums.BlacklistTargetType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class BlacklistEntryResponse {
    private Long id;
    private BlacklistTargetType targetType;
    private Long targetEntityId;
    private String targetLabel;
    private Long fraudReportId;
    private String reason;
    private boolean active;
    private Instant createdAt;
}
