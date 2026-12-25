package com.TrackFlow.tracking.events;

import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;

import java.time.Instant;
import java.util.UUID;

public record ShipmentStatusChangedEvent(
        UUID eventId,
        String trackingNumber,
        UUID customerId,
        ShipmentStatus previousStatus,
        ShipmentStatus newStatus,
        PlaceType placeType,
        String place,
        String cityCode,
        String changedByName,
        Instant occurredAt,
        FailureReason failureReason
) {
}
