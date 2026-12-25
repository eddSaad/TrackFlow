package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.FailureReason;

import java.math.BigDecimal;
import java.util.List;

/** The parcels that a driver could not deliver and must bring back to the warehouse. */
public record HomeReturnsResponse(DriverResponse driver, List<Parcel> parcels) {

    public record Parcel(
            String trackingNumber,
            BigDecimal weightKg,
            FailureReason reason,
            int failedTries,
            NextStepResponse nextStep
    ) {

        private static Parcel from(DeliveryTry deliveryTry) {
            Shipment shipment = deliveryTry.getShipment();
            return new Parcel(shipment.getTrackingNumber(), shipment.getWeightKg(), deliveryTry.getFailureReason(),
                    shipment.getFailedTries(),
                    NextStepResponse.from(shipment.nextStepAfterArrival(deliveryTry.getCityCode())));
        }
    }

    /** All the tries are of the same driver. */
    public static HomeReturnsResponse from(List<DeliveryTry> tries) {
        return new HomeReturnsResponse(DriverResponse.of(tries.getFirst()), tries.stream().map(Parcel::from).toList());
    }
}
