package com.offertrust.candidate.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class ConsentRequest {
    @NotNull(message = "Organization ID is required")
    private Long organizationId;
    private boolean canViewOfferCount = true;
    private boolean canViewCompensation = false;
    private Instant expiresAt;
}
