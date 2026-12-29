package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.validation.WeightKg;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record QuoteCollectionRequest(@NotNull @WeightKg BigDecimal weightKg) {
}
