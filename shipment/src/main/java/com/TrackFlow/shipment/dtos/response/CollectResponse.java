package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.entities.Shipment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The shipment created at the door. */
public record CollectResponse(
        String trackingNumber,
        BigDecimal weightKg,
        Price price,
        LocalDate expectedDeliveryDate
) {
    public static CollectResponse from(Shipment shipment) {
        return new CollectResponse(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.getPrice(),
                shipment.getExpectedDeliveryDate());
    }
}
