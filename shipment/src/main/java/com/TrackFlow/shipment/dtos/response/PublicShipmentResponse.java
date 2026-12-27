package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.ShipmentGroup;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;

import java.time.LocalDate;

/** Everybody can read it, so it has no name, no agency and no amount. */
public record PublicShipmentResponse(
        String trackingNumber,
        ShipmentStatus status,
        String originCityCode,
        String destinationCityCode,
        LocalDate expectedDeliveryDate
) {

    /** The expected date is null when the recipient does not wait for the parcel anymore. */
    public static PublicShipmentResponse from(Shipment shipment) {
        boolean onTheWay = ShipmentGroup.ON_THE_WAY.getStatuses().contains(shipment.getStatus());
        return new PublicShipmentResponse(
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                shipment.getOrigin().cityCode(),
                shipment.getDestination().cityCode(),
                onTheWay ? shipment.getExpectedDeliveryDate() : null);
    }
}
