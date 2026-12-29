package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.enums.HalfDay;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** A parcel that a driver must bring to the warehouse with its cash. */
public record CollectedParcelResponse(
        String trackingNumber,
        BigDecimal weightKg,
        BigDecimal cash,
        LocalDate visitDay,
        HalfDay halfDay,
        Instant collectedAt
) {
    public static CollectedParcelResponse from(CollectionRequest request) {
        return new CollectedParcelResponse(request.getShipment().getTrackingNumber(),
                request.getShipment().getWeightKg(), request.cash(),
                request.getVisitDay(), request.getHalfDay(), request.getFinishedAt());
    }
}
