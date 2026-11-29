package com.offertrust.candidate.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ConsentResponse {
    private Long id;
    private Long candidateId;
    private Long organizationId;
    private String organizationName;
    private boolean canViewOfferCount;
    private boolean canViewCompensation;
    private Instant expiresAt;
}
