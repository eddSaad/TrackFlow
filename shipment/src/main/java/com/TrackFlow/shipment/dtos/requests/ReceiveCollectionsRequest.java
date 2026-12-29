package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.validation.Amount;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/** The cash is the total of these parcels. */
public record ReceiveCollectionsRequest(
        @NotNull UUID driverId,
        @NotEmpty Set<@NotBlank String> trackingNumbers,
        @NotNull @Amount BigDecimal cashReceived
) {
}
