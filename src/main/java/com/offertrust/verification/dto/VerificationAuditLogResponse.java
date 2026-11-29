package com.offertrust.verification.dto;

import com.offertrust.iam.enums.Role;
import com.offertrust.verification.enums.VerificationAction;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class VerificationAuditLogResponse {
    private Long id;
    private Long targetUserId;
    private Long documentId;
    private Long actorId;
    private String actorName;
    private Role actorRole;
    private VerificationAction action;
    private String previousStatus;
    private String newStatus;
    private String remarks;
    private String rejectionReason;
    private Instant createdAt;
}
