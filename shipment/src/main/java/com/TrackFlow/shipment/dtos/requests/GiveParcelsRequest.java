package com.TrackFlow.shipment.dtos.requests;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record GiveParcelsRequest(
        @NotNull UUID roundId,
        @NotEmpty Set<@NotBlank String> trackingNumbers
) {
}
