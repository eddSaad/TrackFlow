package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.MoveReason;

import java.math.BigDecimal;

/** A parcel at the desk of an agency, with the customer that the agent deals with. */
public record DeskParcelResponse(
        String trackingNumber,
        BigDecimal weightKg,
        MoveReason reason,
        DeliveryMode deliveryMode,
        Person person,
        TargetAgencyResponse target
) {

    public record Person(String name, String phone) {
    }

    /** The sender brought the parcel, or takes it back. */
    public static DeskParcelResponse withSender(Shipment shipment) {
        return from(shipment, new Person(shipment.getSenderName(), shipment.getSenderPhone()));
    }

    /** The recipient, or the sender when the parcel goes back. */
    public static DeskParcelResponse withCollector(Shipment shipment) {
        return shipment.moveReason() == MoveReason.DELIVERY
                ? from(shipment, new Person(shipment.getRecipient().name(), shipment.getRecipient().phone()))
                : withSender(shipment);
    }

    private static DeskParcelResponse from(Shipment shipment, Person person) {
        return new DeskParcelResponse(shipment.getTrackingNumber(), shipment.getWeightKg(), shipment.moveReason(),
                shipment.getDeliveryMode(), person, TargetAgencyResponse.of(shipment));
    }
}
