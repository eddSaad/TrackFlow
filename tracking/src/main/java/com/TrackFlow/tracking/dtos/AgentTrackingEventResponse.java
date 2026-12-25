package com.TrackFlow.tracking.dtos;

import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;

import java.time.Instant;

public record AgentTrackingEventResponse(
        ShipmentStatus previousStatus,
        ShipmentStatus newStatus,
        PlaceType placeType,
        String place,
        String cityCode,
        String changedByName,
        Instant occurredAt,
        FailureReason failureReason
) {

    public static AgentTrackingEventResponse from(TrackingEvent event) {
        return new AgentTrackingEventResponse(event.getPreviousStatus(), event.getNewStatus(),
                event.getPlaceType(), event.getPlace(), event.getCityCode(), event.getChangedByName(), event.getOccurredAt(),
                event.getFailureReason());
    }
}
