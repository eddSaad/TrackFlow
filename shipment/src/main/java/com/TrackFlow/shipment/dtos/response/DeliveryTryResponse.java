package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.DeliveryTry;
import com.TrackFlow.shipment.entities.enums.DeliveryResult;
import com.TrackFlow.shipment.entities.enums.FailureReason;
import com.TrackFlow.shipment.entities.enums.ReceivedBy;

import java.time.Instant;

/** A home delivery for the agents. The reason is only for FAILED, the person who received the parcel for DELIVERED. */
public record DeliveryTryResponse(
        String driverName,
        Instant takenAt,
        Instant finishedAt,
        DeliveryResult result,
        FailureReason reason,
        ReceivedBy receivedBy,
        String receivedByName
) {

    public static DeliveryTryResponse from(DeliveryTry deliveryTry) {
        return new DeliveryTryResponse(deliveryTry.getDriverName(), deliveryTry.getTakenAt(),
                deliveryTry.getFinishedAt(), deliveryTry.getResult(), deliveryTry.getFailureReason(),
                deliveryTry.getReceivedBy(), deliveryTry.getReceivedByName());
    }
}
