package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Recipient;
import com.TrackFlow.shipment.entities.Shipment;

/** A customer to meet or to call. */
public record PersonResponse(String name, String phone) {

    public static PersonResponse senderOf(Shipment shipment) {
        return new PersonResponse(shipment.getSenderName(), shipment.getSenderPhone());
    }

    public static PersonResponse recipientOf(Shipment shipment) {
        return of(shipment.getRecipient());
    }

    public static PersonResponse senderOf(CollectionRequest request) {
        return new PersonResponse(request.getSender().name(), request.getSender().phone());
    }

    public static PersonResponse of(Recipient recipient) {
        return new PersonResponse(recipient.name(), recipient.phone());
    }
}
