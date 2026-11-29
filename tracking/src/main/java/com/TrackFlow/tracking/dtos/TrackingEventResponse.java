package com.TrackFlow.tracking.dtos;

import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record TrackingEventResponse(
        @NotBlank String trackingNumber,
        ShipmentStatus previousStatus,
        @NotNull ShipmentStatus newStatus,
        @NotNull Instant occurredAt
) {}