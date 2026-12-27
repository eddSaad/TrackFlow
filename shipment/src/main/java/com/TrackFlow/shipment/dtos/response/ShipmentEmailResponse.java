package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.dtos.clients.AgencyResponse;
import com.TrackFlow.shipment.dtos.clients.CityResponse;
import com.TrackFlow.shipment.entities.CashAmount;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.ReturnReason;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;

import java.time.Instant;
import java.time.LocalDate;

/** What the notification service needs to write an email about a shipment, and nothing more. */
public record ShipmentEmailResponse(
        String trackingNumber,
        ShipmentStatus status,
        Instant statusChangedAt,
        DeliveryMode deliveryMode,
        LocalDate expectedDeliveryDate,
        LocalDate lastDayToCollect,
        boolean atOriginAgency,
        boolean givenBack,
        Person sender,
        Person recipient,
        Agency origin,
        Agency destination,
        CashAmount settlement,
        ReturnReason returnReason
) {

    /** The email is null when there is none. */
    public record Person(String name, String email) {
    }

    public record Agency(String agencyName, String cityNameFr, String cityNameAr, String address, String phone) {

        /** The name is the one saved in the shipment, as everywhere else. */
        public static Agency from(String agencyName, CityResponse city, AgencyResponse agency) {
            return new Agency(agencyName, city.nameFr(), city.nameAr(), agency.address(), agency.phone());
        }
    }

    public static ShipmentEmailResponse from(Shipment shipment, Instant statusChangedAt,
                                             Agency origin, Agency destination) {
        return new ShipmentEmailResponse(
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                statusChangedAt,
                shipment.getDeliveryMode(),
                shipment.getExpectedDeliveryDate(),
                shipment.getLastDayToCollect(),
                shipment.isAtOriginAgency(),
                shipment.getGivenBack() != null,
                new Person(shipment.getSenderName(), shipment.getSenderEmail()),
                new Person(shipment.getRecipient().name(), shipment.getRecipient().email()),
                origin,
                destination,
                shipment.settlement().orElse(null),
                shipment.returnReason().orElse(null)
        );
    }
}
