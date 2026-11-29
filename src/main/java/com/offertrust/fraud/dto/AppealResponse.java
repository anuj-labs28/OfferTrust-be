package com.offertrust.fraud.dto;

import com.offertrust.fraud.enums.AppealStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class AppealResponse {
    private Long id;
    private Long blacklistEntryId;
    private Long submittedById;
    private String submittedByName;
    private String explanation;
    private AppealStatus status;
    private String decisionNotes;
    private Instant createdAt;
}
