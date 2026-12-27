package com.TrackFlow.notification.dtos.clients;

import com.TrackFlow.notification.entities.DeliveryMode;
import com.TrackFlow.notification.entities.ReturnReason;
import com.TrackFlow.notification.entities.ShipmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the shipment service gives to write an email. */
public record ShipmentEmailData(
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
        Settlement settlement,
        ReturnReason returnReason
) {

    /** The email is null when there is none. */
    public record Person(String name, String email) {
    }

    public record Agency(String agencyName, String cityNameFr, String cityNameAr, String address, String phone) {
    }

    /** The refund of a canceled parcel or the return fee of a returned one, in MAD. */
    public record Settlement(BigDecimal amount) {
    }
}
