package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.enums.ClosingReason;
import com.TrackFlow.shipment.entities.enums.CollectionState;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.HalfDay;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A collection request for the agents of its agency, without the ID number of the sender. */
public record CollectionResponse(
        UUID id,
        CollectionState state,
        LocalDate visitDay,
        HalfDay halfDay,
        PersonResponse sender,
        String collectionAddress,
        PersonResponse recipient,
        TargetAgencyResponse destination,
        DeliveryMode deliveryMode,
        String streetAddress,
        boolean moreThan20Kg,
        String driverName,
        int missedVisits,
        ClosingReason closingReason,
        String trackingNumber,
        String recordedByName,
        Instant createdAt,
        Instant finishedAt
) {

    public static CollectionResponse from(CollectionRequest request) {
        return new CollectionResponse(
                request.getId(),
                request.getState(),
                request.getVisitDay(),
                request.getHalfDay(),
                PersonResponse.senderOf(request),
                request.getCollectionAddress(),
                PersonResponse.of(request.getRecipient()),
                TargetAgencyResponse.of(request.getDestination()),
                request.getDeliveryMode(),
                request.getStreetAddress(),
                request.isMoreThan20Kg(),
                request.getDriver() == null ? null : request.getDriver().name(),
                request.getMissedVisits(),
                request.getClosingReason(),
                request.getShipment() == null ? null : request.getShipment().getTrackingNumber(),
                request.getRecordedByName(),
                request.getCreatedAt(),
                request.getFinishedAt());
    }
}
