package com.TrackFlow.notification.events;

import com.TrackFlow.notification.entities.ShipmentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** The part of the event of the shipment service that is needed here. */
public record ShipmentStatusChangedEvent(
        @NotBlank String trackingNumber,
        @NotNull ShipmentStatus newStatus,
        @NotNull Instant occurredAt
) {
}
