package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.FailureReason;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** The home deliveries of a city: without driver, with a driver who has not taken the parcel, and on the road. */
public record HomesResponse(List<Parcel> toGive, List<Parcel> given, List<Parcel> out) {

    /** The driver is null in toGive. */
    public record Parcel(
            String trackingNumber,
            BigDecimal weightKg,
            PersonResponse recipient,
            String streetAddress,
            LocalDate expectedDeliveryDate,
            int failedTries,
            FailureReason lastFailureReason,
            boolean addressToCorrect,
            DriverResponse driver
    ) {

        public static Parcel withoutDriver(Shipment shipment) {
            return from(shipment, null);
        }

        public static Parcel withDriver(DeliveryTry deliveryTry) {
            return from(deliveryTry.getShipment(), DriverResponse.of(deliveryTry));
        }

        private static Parcel from(Shipment shipment, DriverResponse driver) {
            return new Parcel(shipment.getTrackingNumber(), shipment.getWeightKg(),
                    PersonResponse.recipientOf(shipment), shipment.getStreetAddress(),
                    shipment.getExpectedDeliveryDate(), shipment.getFailedTries(), shipment.getLastFailureReason(),
                    shipment.isAddressToCorrect(), driver);
        }
    }
}
