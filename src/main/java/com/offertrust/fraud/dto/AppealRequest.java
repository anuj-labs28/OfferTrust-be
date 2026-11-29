package com.offertrust.fraud.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealRequest {
    @NotNull(message = "Blacklist entry ID is required")
    private Long blacklistEntryId;

    @NotBlank(message = "Explanation is required")
    private String explanation;
}
