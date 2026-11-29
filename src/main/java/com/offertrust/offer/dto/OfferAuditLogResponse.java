package com.offertrust.offer.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class OfferAuditLogResponse {
    private Long id;
    private String actorName;
    private String actorRole;
    private String action;
    private String details;
    private Instant createdAt;
}
