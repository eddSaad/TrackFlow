package com.TrackFlow.tracking.events;

import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;

import java.time.Instant;
import java.util.UUID;

public record ShipmentCreatedEvent(
        UUID eventId,
        String trackingNumber,
        UUID customerId,
        ShipmentStatus newStatus,
        PlaceType placeType,
        String place,
        String cityCode,
        String changedByName,
        Instant occurredAt
) {
}
