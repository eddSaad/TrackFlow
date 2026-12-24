package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.Price;
import com.TrackFlow.shipment.entities.Recipient;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Without employee data and without internal ids. */
public record CustomerShipmentResponse(
        String trackingNumber,
        ShipmentStatus status,
        Recipient recipient,
        Agency origin,
        Agency destination,
        DeliveryMode deliveryMode,
        String streetAddress,
        BigDecimal weightKg,
        int distanceKm,
        Price price,
        LocalDate expectedDeliveryDate,
        Instant createdAt,
        Instant updatedAt
) {

    public record Agency(String agencyName, String cityCode) {

        private static Agency from(AgencySnapshot agency) {
            return new Agency(agency.agencyName(), agency.cityCode());
        }
    }

    public static CustomerShipmentResponse from(Shipment shipment) {
        return new CustomerShipmentResponse(
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                shipment.getRecipient(),
                Agency.from(shipment.getOrigin()),
                Agency.from(shipment.getDestination()),
                shipment.getDeliveryMode(),
                shipment.getStreetAddress(),
                shipment.getWeightKg(),
                shipment.getDistanceKm(),
                shipment.getPrice(),
                shipment.getExpectedDeliveryDate(),
                shipment.getCreatedAt(),
                shipment.getUpdatedAt()
        );
    }
}
