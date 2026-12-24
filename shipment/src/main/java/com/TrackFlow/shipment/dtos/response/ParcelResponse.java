package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.MoveReason;

import java.math.BigDecimal;

public record ParcelResponse(String trackingNumber, BigDecimal weightKg, MoveReason reason) {

    public static ParcelResponse from(Shipment shipment) {
        return new ParcelResponse(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.moveReason());
    }
}
