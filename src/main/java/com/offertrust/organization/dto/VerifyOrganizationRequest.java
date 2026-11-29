package com.offertrust.organization.dto;

import com.offertrust.organization.enums.OrganizationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VerifyOrganizationRequest {
    @NotNull(message = "Organization status is required")
    private OrganizationStatus status;
}
