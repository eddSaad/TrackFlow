package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.MoveReason;

import java.math.BigDecimal;

/** For the dispatcher: no name and no phone of a customer. */
public record TripParcelResponse(
        String trackingNumber,
        BigDecimal weightKg,
        MoveReason reason,
        DeliveryMode deliveryMode,
        TargetAgencyResponse target
) {

    public static TripParcelResponse from(Shipment shipment) {
        return new TripParcelResponse(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.moveReason(),
                shipment.getDeliveryMode(), TargetAgencyResponse.of(shipment));
    }
}
