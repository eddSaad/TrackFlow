package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.validation.WeightKg;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record QuoteRequest(
        @NotNull UUID destinationAgencyId,
        @NotNull DeliveryMode deliveryMode,
        @NotNull @WeightKg BigDecimal weightKg,
        Boolean collectedAtHome
) {
    public QuoteRequest {
        collectedAtHome = collectedAtHome != null && collectedAtHome;
    }
}
