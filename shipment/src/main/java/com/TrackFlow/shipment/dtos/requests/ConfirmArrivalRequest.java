package com.TrackFlow.shipment.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** Empty when the driver came back without a parcel. */
public record ConfirmArrivalRequest(@NotNull Set<@NotBlank String> trackingNumbers) {
}
