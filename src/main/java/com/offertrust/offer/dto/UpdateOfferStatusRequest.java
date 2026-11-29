package com.offertrust.offer.dto;

import com.offertrust.offer.enums.OfferStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateOfferStatusRequest {
    @NotNull(message = "Offer status is required")
    private OfferStatus offerStatus;

    private String remarks;
}
