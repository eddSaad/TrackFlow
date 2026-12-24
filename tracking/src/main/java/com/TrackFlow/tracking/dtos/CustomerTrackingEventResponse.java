package com.TrackFlow.tracking.dtos;

import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;

import java.time.Instant;

/** Without the agency and the employee. */
public record CustomerTrackingEventResponse(
        ShipmentStatus previousStatus,
        ShipmentStatus newStatus,
        String cityCode,
        Instant occurredAt
) {

    public static CustomerTrackingEventResponse from(TrackingEvent event) {
        return new CustomerTrackingEventResponse(
                event.getPreviousStatus(), event.getNewStatus(), event.getCityCode(), event.getOccurredAt());
    }
}
