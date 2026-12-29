package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.validation.Amount;
import com.TrackFlow.shipment.validation.WeightKg;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** idChecked: the driver saw the ID card of the sender, with the right number. */
public record CollectParcelRequest(
        @NotNull @AssertTrue Boolean idChecked,
        @NotNull @WeightKg BigDecimal weightKg,
        @NotNull @Amount BigDecimal cashReceived
) {
}
