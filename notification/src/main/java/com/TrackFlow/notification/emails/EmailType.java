package com.TrackFlow.notification.emails;

import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.dtos.clients.ShipmentEmailData.Person;
import com.TrackFlow.notification.entities.ShipmentStatus;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

/** The emails about a shipment, and who receives them. */
@RequiredArgsConstructor
public enum EmailType {
    IN_TRANSIT("in-transit", false),
    OUT_FOR_DELIVERY("out-for-delivery", false),
    READY_TO_COLLECT("ready-to-collect", false),
    DELIVERED("delivered", true),
    RETURNING("returning", true),
    RETURNED("returned", true),
    CANCELED("canceled", true);

    /** Start of the keys in the message files. */
    private final String key;
    private final boolean forSender;

    /** Empty for a status without email. */
    public static Optional<EmailType> of(ShipmentStatus status) {
        return switch (status) {
            case IN_TRANSIT -> Optional.of(IN_TRANSIT);
            case OUT_FOR_DELIVERY -> Optional.of(OUT_FOR_DELIVERY);
            case READY_TO_COLLECT -> Optional.of(READY_TO_COLLECT);
            case DELIVERED -> Optional.of(DELIVERED);
            case RETURNING -> Optional.of(RETURNING);
            case RETURNED -> Optional.of(RETURNED);
            case CANCELED -> Optional.of(CANCELED);
            case CREATED, RECEIVED_AT_AGENCY, AT_ORIGIN_WAREHOUSE, AT_DESTINATION_WAREHOUSE, DELIVERY_FAILED ->
                    Optional.empty();
        };
    }

    public Person receiver(ShipmentEmailData shipment) {
        return forSender ? shipment.sender() : shipment.recipient();
    }

    /** The sender has an account, the recipient uses the public page. */
    String path() {
        return forSender ? "/customer/shipments/" : "/track/";
    }

    String buttonKey() {
        return forSender ? "button.sender" : "button.recipient";
    }

    String key(String name) {
        return key + "." + name;
    }
}
