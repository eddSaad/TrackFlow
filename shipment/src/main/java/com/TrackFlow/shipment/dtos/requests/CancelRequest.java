package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.validation.Amount;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** The refund that the agent saw. */
public record CancelRequest(@NotNull @Amount BigDecimal refund) {
}
