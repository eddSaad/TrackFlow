package com.TrackFlow.shipment.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

/** Parcels to give to a driver, or that he brings back. */
public record DriverParcelsRequest(
        @NotNull UUID driverId,
        @NotEmpty Set<@NotBlank String> trackingNumbers
) {
}
