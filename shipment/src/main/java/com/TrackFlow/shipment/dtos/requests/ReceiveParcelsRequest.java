package com.TrackFlow.shipment.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record ReceiveParcelsRequest(@NotEmpty Set<@NotBlank String> trackingNumbers) {
}
