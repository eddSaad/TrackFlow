package com.TrackFlow.shipment.dtos.requests;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record GiveCollectionsRequest(
        @NotNull UUID driverId,
        @NotEmpty Set<@NotNull UUID> collectionIds
) {
}
