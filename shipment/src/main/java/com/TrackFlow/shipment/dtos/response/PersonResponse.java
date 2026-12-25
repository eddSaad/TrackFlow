package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.Shipment;

/** A customer to meet or to call. */
public record PersonResponse(String name, String phone) {

    public static PersonResponse senderOf(Shipment shipment) {
        return new PersonResponse(shipment.getSenderName(), shipment.getSenderPhone());
    }

    public static PersonResponse recipientOf(Shipment shipment) {
        return new PersonResponse(shipment.getRecipient().name(), shipment.getRecipient().phone());
    }
}
