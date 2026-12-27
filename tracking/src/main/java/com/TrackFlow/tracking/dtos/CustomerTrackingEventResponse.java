package com.TrackFlow.tracking.dtos;

import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;

import java.time.Instant;

/** Without the name of the employee. */
public record CustomerTrackingEventResponse(
        ShipmentStatus previousStatus,
        ShipmentStatus newStatus,
        PlaceType placeType,
        String place,
        String cityCode,
        Instant occurredAt,
        FailureReason failureReason
) {

    public static CustomerTrackingEventResponse from(TrackingEvent event) {
        return new CustomerTrackingEventResponse(
                event.getPreviousStatus(), event.getNewStatus(),
                event.getPlaceType(), event.getPlace(), event.getCityCode(), event.getOccurredAt(),
                event.getFailureReason());
    }
}
