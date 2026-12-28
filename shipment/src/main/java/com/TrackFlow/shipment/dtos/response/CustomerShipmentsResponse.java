package com.TrackFlow.shipment.dtos.response;

import com.TrackFlow.shipment.dtos.response.CustomerShipmentResponse.Agency;
import com.TrackFlow.shipment.entities.CashAmount;
import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.FailureReason;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** One page of the shipments of a customer. The counts and the parcels to take back do not depend on the page. */
public record CustomerShipmentsResponse(
        List<Item> shipments,
        int page,
        int size,
        long totalElements,
        int totalPages,
        Counts counts,
        List<ToTakeBack> toTakeBack
) {

    /** The failure reason is null when the status is not DELIVERY_FAILED. */
    public record Item(
            String trackingNumber,
            ShipmentStatus status,
            FailureReason failureReason,
            String recipientName,
            Agency destination,
            LocalDate expectedDeliveryDate,
            Instant statusChangedAt,
            boolean givenBack
    ) {

        public static Item from(Shipment shipment, Instant statusChangedAt) {
            FailureReason failureReason =
                    shipment.getStatus() == ShipmentStatus.DELIVERY_FAILED ? shipment.getLastFailureReason() : null;
            return new Item(shipment.getTrackingNumber(), shipment.getStatus(), failureReason,
                    shipment.getRecipient().name(),
                    Agency.from(shipment.getDestination()), shipment.getExpectedDeliveryDate(), statusChangedAt,
                    shipment.getGivenBack() != null);
        }
    }

    public record Counts(long all, long onTheWay, long delivered, long returnedOrCanceled) {
    }

    /** A returned or canceled parcel at its origin agency, and what is paid when the customer takes it back. */
    public record ToTakeBack(String trackingNumber, Agency agency, CashAmount settlement) {

        public static ToTakeBack from(Shipment shipment) {
            return new ToTakeBack(shipment.getTrackingNumber(), Agency.from(shipment.getOrigin()),
                    shipment.settlement().orElseThrow());
        }
    }
}
