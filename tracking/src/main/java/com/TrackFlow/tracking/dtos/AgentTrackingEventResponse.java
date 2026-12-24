package com.TrackFlow.tracking.dtos;

import com.TrackFlow.tracking.entities.TrackingEvent;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;

import java.time.Instant;

public record AgentTrackingEventResponse(
        ShipmentStatus previousStatus,
        ShipmentStatus newStatus,
        String place,
        String cityCode,
        String changedByName,
        Instant occurredAt
) {

    public static AgentTrackingEventResponse from(TrackingEvent event) {
        return new AgentTrackingEventResponse(event.getPreviousStatus(), event.getNewStatus(), event.getPlace(),
                event.getCityCode(), event.getChangedByName(), event.getOccurredAt());
    }
}
