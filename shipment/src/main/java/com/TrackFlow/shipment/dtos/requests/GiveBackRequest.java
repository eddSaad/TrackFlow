package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.validation.Amount;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** The refund or the return fee that the agent saw. */
public record GiveBackRequest(@NotNull @Amount BigDecimal amount) {
}
