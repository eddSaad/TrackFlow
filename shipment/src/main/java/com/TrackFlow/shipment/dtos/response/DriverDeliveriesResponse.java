package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.AfterFailure;
import com.TrackFlow.shipment.entities.enums.FailureReason;

import java.math.BigDecimal;
import java.util.List;

/** The home deliveries of a driver. He sees the recipient only while he has the parcel to deliver. */
public record DriverDeliveriesResponse(List<ToTake> toTake, List<ToDeliver> toDeliver, List<ToBringBack> toBringBack) {

    public record ToTake(String trackingNumber, BigDecimal weightKg, String streetAddress) {

        public static ToTake from(DeliveryTry deliveryTry) {
            Shipment shipment = deliveryTry.getShipment();
            return new ToTake(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.getStreetAddress());
        }
    }

    /** The tries that do not count do not change the try number. */
    public record ToDeliver(
            String trackingNumber,
            BigDecimal weightKg,
            PersonResponse recipient,
            String streetAddress,
            String cityCode,
            int tryNumber
    ) {

        public static ToDeliver from(DeliveryTry deliveryTry) {
            Shipment shipment = deliveryTry.getShipment();
            return new ToDeliver(shipment.getTrackingNumber(), shipment.getWeightKg(),
                    PersonResponse.recipientOf(shipment), shipment.getStreetAddress(), deliveryTry.getCityCode(),
                    shipment.getFailedTries() + 1);
        }
    }

    public record ToBringBack(String trackingNumber, BigDecimal weightKg, FailureReason reason, AfterFailure next) {

        public static ToBringBack from(DeliveryTry deliveryTry) {
            Shipment shipment = deliveryTry.getShipment();
            return new ToBringBack(shipment.getTrackingNumber(), shipment.getWeightKg(),
                    deliveryTry.getFailureReason(), shipment.afterFailure());
        }
    }
}
