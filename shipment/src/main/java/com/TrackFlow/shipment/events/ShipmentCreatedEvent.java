package com.TrackFlow.shipment.events;

import com.TrackFlow.shipment.entities.enums.PlaceType;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;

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
